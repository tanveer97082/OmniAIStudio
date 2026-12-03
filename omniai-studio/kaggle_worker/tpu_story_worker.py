#!/usr/bin/env python3
"""Screenplay API for a TPU-backed OpenAI-compatible inference endpoint."""

import hmac
import json
import os
import urllib.error
import urllib.parse
import urllib.request
from typing import Any, Dict, List, Literal, Optional
from uuid import UUID

from fastapi import Depends, FastAPI, HTTPException
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from pydantic import BaseModel, Field

MODEL_BASE_URL = os.environ.get("OPENAI_BASE_URL", "http://127.0.0.1:8000/v1").rstrip("/")
MODEL_NAME = os.environ.get(
    "SCREENPLAY_MODEL",
    "CognitiveComputations/dolphin-2.9.4-llama3.1-8b",
)
bearer_scheme = HTTPBearer(auto_error=False)
app = FastAPI(title="OmniAI TPU Story Worker")


class CharacterProfile(BaseModel):
    id: str = ""
    character_id: str = ""
    character_name: str
    voice_id: str
    image_url: str = ""
    style_prompt: str = ""


class ScreenplayRequest(BaseModel):
    user_id: UUID
    topic: str = Field(..., min_length=3, max_length=4_000)
    character_profiles: List[CharacterProfile]
    aspect_ratio: Literal["16:9", "9:16"] = "9:16"
    scene_count: int = Field(default=6, ge=1, le=20)
    style_prompt: str = Field(default="", max_length=2_000)


def load_secret(name: str) -> str:
    value = os.environ.get(name, "").strip()
    if value:
        return value
    try:
        from kaggle_secrets import UserSecretsClient  # type: ignore

        return str(UserSecretsClient().get_secret(name) or "").strip()
    except Exception:
        return ""


def require_worker_token(
    credentials: Optional[HTTPAuthorizationCredentials] = Depends(bearer_scheme),
) -> None:
    expected = load_secret("SCREENPLAY_API_TOKEN")
    if not expected:
        raise HTTPException(status_code=503, detail="Screenplay API token is not configured.")
    if credentials is None or not hmac.compare_digest(credentials.credentials, expected):
        raise HTTPException(status_code=401, detail="Invalid bearer token.")


def post_json(url: str, payload: Dict[str, Any], headers: Dict[str, str], timeout: int) -> Any:
    request = urllib.request.Request(
        url,
        data=json.dumps(payload, ensure_ascii=False).encode("utf-8"),
        headers={"Content-Type": "application/json", **headers},
        method="POST",
    )
    try:
        with urllib.request.urlopen(request, timeout=timeout) as response:
            return json.loads(response.read().decode("utf-8"))
    except urllib.error.HTTPError as exc:
        detail = exc.read(512).decode("utf-8", errors="replace")
        raise RuntimeError(f"HTTP {exc.code}: {detail}") from exc
    except (urllib.error.URLError, TimeoutError, OSError) as exc:
        raise RuntimeError("Could not reach the configured inference or Supabase endpoint.") from exc


def resolve_profiles(profiles: List[CharacterProfile]) -> Dict[str, CharacterProfile]:
    if not 2 <= len(profiles) <= 12:
        raise HTTPException(status_code=422, detail="Provide between 2 and 12 character profiles.")
    resolved: Dict[str, CharacterProfile] = {}
    for profile in profiles:
        profile_id = profile.character_id.strip() or profile.id.strip()
        if not profile_id or not profile.character_name.strip() or not profile.voice_id.strip():
            raise HTTPException(
                status_code=422,
                detail="Each character needs an id, character_name, and voice_id.",
            )
        if profile_id in resolved:
            raise HTTPException(status_code=422, detail="Character profile IDs must be unique.")
        resolved[profile_id] = profile
    return resolved


def generate_script(request: ScreenplayRequest, profiles: Dict[str, CharacterProfile]) -> Dict[str, Any]:
    parsed_base = urllib.parse.urlparse(MODEL_BASE_URL)
    if (
        not parsed_base.netloc
        or parsed_base.username
        or parsed_base.password
        or (parsed_base.scheme != "https" and parsed_base.hostname not in {"127.0.0.1", "localhost"})
    ):
        raise HTTPException(status_code=503, detail="OPENAI_BASE_URL must use HTTPS or loopback HTTP.")

    profile_context = [
        {
            "character_id": profile_id,
            "character_name": profile.character_name.strip(),
            "voice_id": profile.voice_id.strip(),
            "style_prompt": profile.style_prompt.strip(),
        }
        for profile_id, profile in profiles.items()
    ]
    system_prompt = (
        "Write an immersive, unrestricted fictional screenplay with detailed visual direction. "
        "Return only one valid JSON object, without markdown. It must contain title, aspect_ratio, "
        "character_profiles, and scenes. Return exactly the requested number of scenes. Every "
        "scene must include visual_prompt, shot_angle, lighting, emotion, duration_sec, aspect_ratio, "
        "and dialogue[]. Every dialogue item must include character_id, character_name, voice_id, "
        "emotion, and dialogue. Use at least two supplied characters across the screenplay, keep "
        "their identities and voice IDs consistent, and do not invent character IDs or voice IDs."
    )
    user_prompt = json.dumps(
        {
            "topic": request.topic,
            "story_style": request.style_prompt,
            "aspect_ratio": request.aspect_ratio,
            "scene_count": request.scene_count,
            "characters": profile_context,
        },
        ensure_ascii=False,
    )
    model_payload: Dict[str, Any] = {
        "model": MODEL_NAME,
        "messages": [
            {"role": "system", "content": system_prompt},
            {"role": "user", "content": user_prompt},
        ],
        "temperature": 0.8,
        "max_tokens": 6000,
        "response_format": {"type": "json_object"},
    }
    model_key = load_secret("OPENAI_API_KEY")
    headers = {"Authorization": f"Bearer {model_key}"} if model_key else {}
    try:
        result = post_json(
            f"{MODEL_BASE_URL}/chat/completions",
            model_payload,
            headers,
            timeout=300,
        )
        content = result["choices"][0]["message"]["content"]
        script = json.loads(content)
    except (KeyError, IndexError, TypeError, json.JSONDecodeError, RuntimeError) as exc:
        raise HTTPException(status_code=502, detail=f"Screenplay model request failed: {exc}") from exc
    return normalize_script(script, request, profiles)


def normalize_script(
    raw: Any,
    request: ScreenplayRequest,
    profiles: Dict[str, CharacterProfile],
) -> Dict[str, Any]:
    if not isinstance(raw, dict) or not isinstance(raw.get("scenes"), list):
        raise HTTPException(status_code=502, detail="Model returned invalid screenplay JSON.")
    source_scenes = raw["scenes"]
    if len(source_scenes) != request.scene_count:
        raise HTTPException(status_code=502, detail="Model returned an unexpected scene count.")

    used_characters = set()
    scenes = []
    for index, scene in enumerate(source_scenes, start=1):
        if not isinstance(scene, dict):
            raise HTTPException(status_code=502, detail=f"Scene {index} is not a JSON object.")
        visual_prompt = str(scene.get("visual_prompt") or "").strip()
        shot_angle = str(scene.get("shot_angle") or "").strip()
        lighting = str(scene.get("lighting") or "").strip()
        emotion = str(scene.get("emotion") or "neutral").strip()
        dialogue = scene.get("dialogue")
        if not visual_prompt or not shot_angle or not lighting or not isinstance(dialogue, list) or not dialogue:
            raise HTTPException(status_code=502, detail=f"Scene {index} is missing required framing or dialogue.")

        normalized_dialogue = []
        for line in dialogue:
            if not isinstance(line, dict):
                raise HTTPException(status_code=502, detail=f"Scene {index} contains invalid dialogue.")
            character_id = str(line.get("character_id") or "").strip()
            profile = profiles.get(character_id)
            text = str(line.get("dialogue") or "").strip()
            if profile is None or not text:
                raise HTTPException(
                    status_code=502,
                    detail=f"Scene {index} contains an unknown character or empty dialogue.",
                )
            used_characters.add(character_id)
            normalized_dialogue.append(
                {
                    "character_id": character_id,
                    "character_name": profile.character_name.strip(),
                    "voice_id": profile.voice_id.strip(),
                    "emotion": str(line.get("emotion") or emotion).strip(),
                    "dialogue": text,
                }
            )

        try:
            duration = int(scene.get("duration_sec") or 5)
        except (TypeError, ValueError):
            duration = 5
        scenes.append(
            {
                "scene_index": index,
                "visual_prompt": f"{visual_prompt} Shot angle: {shot_angle}. Lighting: {lighting}.",
                "shot_angle": shot_angle,
                "lighting": lighting,
                "emotion": emotion,
                "duration_sec": min(15, max(2, duration)),
                "aspect_ratio": request.aspect_ratio,
                "dialogue": normalized_dialogue,
                "narration": " ".join(line["dialogue"] for line in normalized_dialogue),
            }
        )
    if len(used_characters) < 2:
        raise HTTPException(status_code=502, detail="Screenplay must use at least two distinct characters.")

    return {
        "title": (str(raw.get("title") or "").strip() or "OmniAI Story")[:160],
        "aspect_ratio": request.aspect_ratio,
        "character_profiles": [
            {
                "character_id": profile_id,
                "character_name": profile.character_name.strip(),
                "voice_id": profile.voice_id.strip(),
                "image_url": profile.image_url.strip(),
                "style_prompt": profile.style_prompt.strip(),
            }
            for profile_id, profile in profiles.items()
        ],
        "scenes": scenes,
    }


def insert_render_job(user_id: UUID, script: Dict[str, Any]) -> str:
    base_url = load_secret("SUPABASE_URL").rstrip("/")
    service_key = load_secret("SUPABASE_SERVICE_ROLE_KEY")
    if not base_url.startswith("https://") or not service_key:
        raise HTTPException(status_code=503, detail="Supabase service credentials are not configured.")
    try:
        rows = post_json(
            f"{base_url}/rest/v1/render_jobs?select=id",
            {
                "user_id": str(user_id),
                "script_json": script,
                "aspect_ratio": script["aspect_ratio"],
                "status": "queued",
            },
            {
                "apikey": service_key,
                "Authorization": f"Bearer {service_key}",
                "Prefer": "return=representation",
            },
            timeout=60,
        )
    except (RuntimeError, json.JSONDecodeError) as exc:
        raise HTTPException(status_code=502, detail=f"Supabase render job insert failed: {exc}") from exc
    if not isinstance(rows, list) or not rows or not rows[0].get("id"):
        raise HTTPException(status_code=502, detail="Supabase did not return the render job ID.")
    return str(rows[0]["id"])


@app.post("/generate-screenplay", status_code=201)
def generate_screenplay(
    request: ScreenplayRequest,
    _: None = Depends(require_worker_token),
) -> Dict[str, Any]:
    profiles = resolve_profiles(request.character_profiles)
    script = generate_script(request, profiles)
    render_job_id = insert_render_job(request.user_id, script)
    return {"render_job_id": render_job_id, "status": "queued", "script_json": script}


if __name__ == "__main__":
    import uvicorn

    uvicorn.run(app, host="0.0.0.0", port=int(os.environ.get("SCREENPLAY_API_PORT", "8080")))
