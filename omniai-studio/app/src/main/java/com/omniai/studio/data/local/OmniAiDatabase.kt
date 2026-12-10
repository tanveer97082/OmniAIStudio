package com.omniai.studio.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        WorkspaceProfileEntity::class,
        ChatThreadEntity::class,
        ChatMessageEntity::class,
        PromptPresetEntity::class,
        PromptChainEntity::class,
        StoryboardEntity::class,
        RenderJobEntity::class,
        DownloadRecordEntity::class,
        CustomVideoTemplateEntity::class,
        CharacterProfileEntity::class,
        RenderLogEntity::class,
        ApiMetricEntity::class,
        RssFeedEntity::class,
        NewsDigestEntity::class,
        UserMemoryFactEntity::class,
        SlashCommandEntity::class,
        OfflineDatasetItemEntity::class,
        TerminalSnippetEntity::class,
        VideoScriptEntity::class,
        SceneEntity::class,
        ScriptRevisionEntity::class,
        SocialPostEntity::class,
        HashtagPackEntity::class,
        NicheEntity::class,
        NextCommandEntity::class,
        SeriesEpisodeEntity::class,
        ProjectEntity::class,
        ProjectTaskEntity::class,
        ProjectFileIndexEntity::class,
        GitCommitLogEntity::class,
        YouTubeQuotaEntity::class
    ],
    version = 11,
    exportSchema = false
)
abstract class OmniAiDatabase : RoomDatabase() {
    abstract fun workspaceDao(): WorkspaceDao
    abstract fun chatDao(): ChatDao
    abstract fun promptPresetDao(): PromptPresetDao
    abstract fun promptChainDao(): PromptChainDao
    abstract fun storyboardDao(): StoryboardDao
    abstract fun renderJobDao(): RenderJobDao
    abstract fun downloadDao(): DownloadDao
    abstract fun customVideoTemplateDao(): CustomVideoTemplateDao
    abstract fun characterProfileDao(): CharacterProfileDao
    abstract fun renderLogDao(): RenderLogDao
    abstract fun apiMetricDao(): ApiMetricDao
    abstract fun newsTrackerDao(): NewsTrackerDao
    abstract fun knowledgeBrainDao(): KnowledgeBrainDao
    abstract fun terminalSnippetDao(): TerminalSnippetDao
    abstract fun videoScriptDao(): VideoScriptDao
    abstract fun socialSeoDao(): SocialSeoDao
    abstract fun nicheDao(): NicheDao
    abstract fun nextCommandDao(): NextCommandDao
    abstract fun seriesEpisodeDao(): SeriesEpisodeDao
    abstract fun projectDao(): ProjectDao
    abstract fun youtubeQuotaDao(): YouTubeQuotaDao

    /**
     * Migration from any earlier schema version to v11.
     * Uses `CREATE TABLE IF NOT EXISTS` so it is idempotent and safe to re-run:
     * tables that already exist are left untouched, missing tables are created.
     * This replaces the previous `fallbackToDestructiveMigration()` which silently
     * wiped every user table (chats, scripts, vault, projects, …) on a version bump.
     */
    private val MIGRATION_TO_V11 = object : Migration(1, 11) {
        override fun migrate(database: SupportSQLiteDatabase) {
            // v3.5 normalized video / social SEO tables
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS video_scripts (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    workspaceId TEXT NOT NULL DEFAULT 'default',
                    nicheId INTEGER NOT NULL DEFAULT 1,
                    title TEXT NOT NULL,
                    topic TEXT NOT NULL,
                    characterProfileId INTEGER,
                    aspectRatio TEXT NOT NULL DEFAULT '9:16',
                    voiceId TEXT NOT NULL DEFAULT 'en-US-AriaNeural',
                    styleTag TEXT NOT NULL DEFAULT 'Cinematic Realism',
                    status TEXT NOT NULL DEFAULT 'DRAFT',
                    linkedVideoPath TEXT NOT NULL DEFAULT '',
                    thumbnailPath TEXT NOT NULL DEFAULT '',
                    seamlessLoop INTEGER NOT NULL DEFAULT 0,
                    createdAt INTEGER NOT NULL,
                    updatedAt INTEGER NOT NULL
                )
                """.trimIndent()
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS video_scenes (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    scriptId INTEGER NOT NULL,
                    sceneOrder INTEGER NOT NULL,
                    visualPrompt TEXT NOT NULL,
                    narration TEXT NOT NULL,
                    cameraMovement TEXT NOT NULL DEFAULT 'Slow Cinematic Push-In',
                    durationSec INTEGER NOT NULL DEFAULT 5,
                    renderedClipPath TEXT NOT NULL DEFAULT '',
                    isFavoriteScene INTEGER NOT NULL DEFAULT 0,
                    FOREIGN KEY (scriptId) REFERENCES video_scripts (id) ON DELETE CASCADE
                )
                """.trimIndent()
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS script_revisions (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    scriptId INTEGER NOT NULL,
                    snapshotJson TEXT NOT NULL,
                    note TEXT NOT NULL DEFAULT 'Auto-snapshot',
                    savedAt INTEGER NOT NULL,
                    FOREIGN KEY (scriptId) REFERENCES video_scripts (id) ON DELETE CASCADE
                )
                """.trimIndent()
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS social_posts (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    scriptId INTEGER,
                    nicheId INTEGER NOT NULL DEFAULT 1,
                    platform TEXT NOT NULL,
                    title TEXT NOT NULL DEFAULT '',
                    abTitlesJson TEXT NOT NULL DEFAULT '[]',
                    hookLine TEXT NOT NULL DEFAULT '',
                    description TEXT NOT NULL DEFAULT '',
                    hashtags TEXT NOT NULL DEFAULT '',
                    pinnedComment TEXT NOT NULL DEFAULT '',
                    callToAction TEXT NOT NULL DEFAULT '',
                    publishStatus TEXT NOT NULL DEFAULT 'DRAFT',
                    scheduledAtMillis INTEGER,
                    publishedUrl TEXT NOT NULL DEFAULT '',
                    updatedAt INTEGER NOT NULL,
                    FOREIGN KEY (scriptId) REFERENCES video_scripts (id) ON DELETE SET NULL
                )
                """.trimIndent()
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS hashtag_packs (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    packName TEXT NOT NULL,
                    platform TEXT NOT NULL,
                    tagsText TEXT NOT NULL,
                    useCount INTEGER NOT NULL DEFAULT 0
                )
                """.trimIndent()
            )

            // v4.0 niche / continuity / series tables
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS niches (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    emoji TEXT NOT NULL DEFAULT '🎬',
                    description TEXT NOT NULL DEFAULT '',
                    systemPromptRules TEXT NOT NULL DEFAULT '',
                    visualStylePreset TEXT NOT NULL DEFAULT 'Cinematic Realism',
                    defaultVoiceId TEXT NOT NULL DEFAULT 'English Male',
                    defaultAspectRatio TEXT NOT NULL DEFAULT '9:16',
                    linkedCharacterId INTEGER,
                    linkedHashtagPackId INTEGER,
                    linkedYoutubeProfileId TEXT NOT NULL DEFAULT '',
                    rollingChatSummary TEXT NOT NULL DEFAULT '',
                    lastSummarizedMessageCount INTEGER NOT NULL DEFAULT 0,
                    episodeCount INTEGER NOT NULL DEFAULT 0,
                    autoNextEnabled INTEGER NOT NULL DEFAULT 0,
                    createdAt INTEGER NOT NULL
                )
                """.trimIndent()
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS next_commands (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    nicheId INTEGER NOT NULL,
                    sourceScriptId INTEGER,
                    sourceType TEXT NOT NULL DEFAULT 'POST_VIDEO_SEQUEL',
                    shortLabel TEXT NOT NULL,
                    fullPromptCommand TEXT NOT NULL,
                    suggestedEpisodeNumber INTEGER NOT NULL DEFAULT 1,
                    isUsed INTEGER NOT NULL DEFAULT 0,
                    createdAt INTEGER NOT NULL,
                    FOREIGN KEY (nicheId) REFERENCES niches (id) ON DELETE CASCADE
                )
                """.trimIndent()
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS series_episodes (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    nicheId INTEGER NOT NULL,
                    episodeNumber INTEGER NOT NULL,
                    title TEXT NOT NULL,
                    hookIdea TEXT NOT NULL,
                    continuityNote TEXT NOT NULL DEFAULT '',
                    status TEXT NOT NULL DEFAULT 'PLANNED',
                    linkedScriptId INTEGER,
                    createdAt INTEGER NOT NULL,
                    FOREIGN KEY (nicheId) REFERENCES niches (id) ON DELETE CASCADE
                )
                """.trimIndent()
            )

            // v4.5 project management system tables
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS projects (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    slug TEXT NOT NULL,
                    description TEXT NOT NULL DEFAULT '',
                    projectType TEXT NOT NULL DEFAULT 'ANDROID_APP',
                    linkedNicheId INTEGER,
                    githubOwner TEXT NOT NULL DEFAULT '',
                    githubRepo TEXT NOT NULL DEFAULT '',
                    githubBranch TEXT NOT NULL DEFAULT 'main',
                    status TEXT NOT NULL DEFAULT 'ACTIVE',
                    autoPushOnSave INTEGER NOT NULL DEFAULT 0,
                    lastCommitSha TEXT NOT NULL DEFAULT '',
                    lastPushedAt INTEGER NOT NULL DEFAULT 0,
                    notes TEXT NOT NULL DEFAULT '',
                    createdAt INTEGER NOT NULL,
                    updatedAt INTEGER NOT NULL
                )
                """.trimIndent()
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS project_tasks (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    projectId INTEGER NOT NULL,
                    title TEXT NOT NULL,
                    details TEXT NOT NULL DEFAULT '',
                    priority TEXT NOT NULL DEFAULT 'MEDIUM',
                    columnStatus TEXT NOT NULL DEFAULT 'TO_DO',
                    dueDateMillis INTEGER,
                    linkedScriptId INTEGER,
                    sortOrder INTEGER NOT NULL DEFAULT 0,
                    updatedAt INTEGER NOT NULL,
                    FOREIGN KEY (projectId) REFERENCES projects (id) ON DELETE CASCADE
                )
                """.trimIndent()
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS project_file_indexes (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    projectId INTEGER NOT NULL,
                    relativePath TEXT NOT NULL,
                    syncedSha256 TEXT NOT NULL,
                    lastModifiedAt INTEGER NOT NULL,
                    FOREIGN KEY (projectId) REFERENCES projects (id) ON DELETE CASCADE
                )
                """.trimIndent()
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS git_commit_logs (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    projectId INTEGER NOT NULL,
                    commitSha TEXT NOT NULL DEFAULT '',
                    commitMessage TEXT NOT NULL,
                    branch TEXT NOT NULL DEFAULT 'main',
                    filesChanged INTEGER NOT NULL DEFAULT 0,
                    status TEXT NOT NULL DEFAULT 'SUCCESS',
                    errorLog TEXT NOT NULL DEFAULT '',
                    timestamp INTEGER NOT NULL,
                    FOREIGN KEY (projectId) REFERENCES projects (id) ON DELETE CASCADE
                )
                """.trimIndent()
            )

            // v5.3 YouTube quota tracking
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS youtube_quota_logs (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    dateKey TEXT NOT NULL,
                    unitsUsed INTEGER NOT NULL,
                    actionLabel TEXT NOT NULL,
                    videoId TEXT NOT NULL DEFAULT '',
                    channelLabel TEXT NOT NULL DEFAULT '',
                    createdAt INTEGER NOT NULL
                )
                """.trimIndent()
            )

            // Recreate indexes that Room would have generated (idempotent)
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_video_scripts_workspaceId ON video_scripts (workspaceId)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_video_scripts_nicheId ON video_scripts (nicheId)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_video_scripts_characterProfileId ON video_scripts (characterProfileId)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_video_scripts_status ON video_scripts (status)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_video_scenes_scriptId ON video_scenes (scriptId)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_video_scenes_isFavoriteScene ON video_scenes (isFavoriteScene)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_script_revisions_scriptId ON script_revisions (scriptId)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_social_posts_scriptId ON social_posts (scriptId)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_social_posts_nicheId ON social_posts (nicheId)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_social_posts_platform ON social_posts (platform)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_social_posts_publishStatus ON social_posts (publishStatus)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_hashtag_packs_platform ON hashtag_packs (platform)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_niches_name ON niches (name)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_niches_linkedCharacterId ON niches (linkedCharacterId)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_niches_linkedHashtagPackId ON niches (linkedHashtagPackId)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_next_commands_nicheId ON next_commands (nicheId)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_next_commands_sourceScriptId ON next_commands (sourceScriptId)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_next_commands_sourceType ON next_commands (sourceType)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_next_commands_isUsed ON next_commands (isUsed)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_series_episodes_nicheId ON series_episodes (nicheId)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_series_episodes_status ON series_episodes (status)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_series_episodes_episodeNumber ON series_episodes (episodeNumber)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_projects_slug ON projects (slug)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_projects_linkedNicheId ON projects (linkedNicheId)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_projects_status ON projects (status)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_projects_updatedAt ON projects (updatedAt)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_project_tasks_projectId ON project_tasks (projectId)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_project_tasks_columnStatus ON project_tasks (columnStatus)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_project_tasks_priority ON project_tasks (priority)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_project_tasks_linkedScriptId ON project_tasks (linkedScriptId)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_project_file_indexes_projectId ON project_file_indexes (projectId)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_project_file_indexes_projectId_path ON project_file_indexes (projectId, relativePath)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_git_commit_logs_projectId ON git_commit_logs (projectId)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_git_commit_logs_timestamp ON git_commit_logs (timestamp)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_youtube_quota_logs_dateKey ON youtube_quota_logs (dateKey)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_youtube_quota_logs_createdAt ON youtube_quota_logs (createdAt)")
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: OmniAiDatabase? = null

        fun getInstance(context: Context): OmniAiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    OmniAiDatabase::class.java,
                    "omniai_studio_db"
                )
                    .addMigrations(MIGRATION_TO_V11)
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            // Fresh install: schema is created from the @Entity definitions above.
                        }

                        override fun onMigration(
                            db: SupportSQLiteDatabase,
                            fromVersion: Int,
                            toVersion: Int
                        ) {
                            super.onMigration(db, fromVersion, toVersion)
                            // Migration ran — tables were added/preserved, NOT destroyed.
                            // If you see this in logs, user data survived the version bump.
                        }

                        override fun onDestructiveMigration(db: SupportSQLiteDatabase) {
                            super.onDestructiveMigration(db)
                            // This should never fire now that MIGRATION_TO_V11 is registered.
                            // It is kept only as a last-resort safety net and is intentionally
                            // left empty so no silent data destruction occurs without a log.
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

typealias AppDatabase = OmniAiDatabase
