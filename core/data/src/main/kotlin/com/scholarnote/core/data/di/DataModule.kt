package com.scholarnote.core.data.di

import com.scholarnote.core.data.ai.OfflineOnlyAiAssistantGateway
import com.scholarnote.core.data.ai.OptionalAiAssistantGateway
import com.scholarnote.core.data.repository.DefaultPdfRepository
import com.scholarnote.core.data.repository.DefaultPreferencesRepository
import com.scholarnote.core.data.repository.DefaultWorkspaceBackupRepository
import com.scholarnote.core.data.repository.OfflineFirstScholarRepository
import com.scholarnote.core.data.repository.PdfRepository
import com.scholarnote.core.data.repository.PreferencesRepository
import com.scholarnote.core.data.repository.ScholarRepository
import com.scholarnote.core.data.repository.WorkspaceBackupRepository
import com.scholarnote.core.data.stylus.StylusSettingsGateway
import com.scholarnote.core.data.stylus.SystemStylusSettingsInspector
import com.scholarnote.core.data.sync.OfflineOnlySyncGateway
import com.scholarnote.core.data.sync.OptionalSyncGateway
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    abstract fun bindScholarRepository(
        impl: OfflineFirstScholarRepository
    ): ScholarRepository

    @Binds
    abstract fun bindPreferencesRepository(
        impl: DefaultPreferencesRepository
    ): PreferencesRepository

    @Binds
    abstract fun bindOptionalSyncGateway(
        impl: OfflineOnlySyncGateway
    ): OptionalSyncGateway

    @Binds
    abstract fun bindStylusSettingsGateway(
        impl: SystemStylusSettingsInspector
    ): StylusSettingsGateway

    @Binds
    abstract fun bindPdfRepository(
        impl: DefaultPdfRepository
    ): PdfRepository

    @Binds
    abstract fun bindWorkspaceBackupRepository(
        impl: DefaultWorkspaceBackupRepository
    ): WorkspaceBackupRepository

    @Binds
    abstract fun bindOptionalAiAssistantGateway(
        impl: OfflineOnlyAiAssistantGateway
    ): OptionalAiAssistantGateway
}
