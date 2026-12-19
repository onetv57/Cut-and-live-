package com.example.data.repository

import com.example.data.local.PrismProfileEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.ShotCastDao
import com.example.model.AspectRatioOption
import com.example.model.BgmAudioTrack
import com.example.model.CanvasBackgroundStyle
import com.example.model.ChromaKeySettings
import com.example.model.PipOverlayClip
import com.example.model.PrismProfile
import com.example.model.SoundEffectItem
import com.example.model.TextOverlayItem
import com.example.model.TimelineClip
import com.example.model.VideoFilterPreset
import com.example.model.VideoProject
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class StudioRepository(private val dao: ShotCastDao) {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val clipsListType = Types.newParameterizedType(List::class.java, TimelineClip::class.java)
    private val clipsAdapter = moshi.adapter<List<TimelineClip>>(clipsListType)

    private val overlaysListType = Types.newParameterizedType(List::class.java, TextOverlayItem::class.java)
    private val overlaysAdapter = moshi.adapter<List<TextOverlayItem>>(overlaysListType)

    private val pipAdapter = moshi.adapter(PipOverlayClip::class.java)
    private val bgmAdapter = moshi.adapter(BgmAudioTrack::class.java)
    private val sfxListType = Types.newParameterizedType(List::class.java, SoundEffectItem::class.java)
    private val sfxAdapter = moshi.adapter<List<SoundEffectItem>>(sfxListType)
    private val chromaKeyAdapter = moshi.adapter(ChromaKeySettings::class.java)

    val projects: Flow<List<VideoProject>> = dao.observeAllProjects().map { list ->
        list.map { it.toDomain() }
    }

    val prismProfiles: Flow<List<PrismProfile>> = dao.observePrismProfiles().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun getProject(id: Long): VideoProject? = dao.getProjectById(id)?.toDomain()

    suspend fun saveProject(project: VideoProject): Long {
        val updated = project.copy(updatedAtMs = System.currentTimeMillis())
        return dao.upsertProject(updated.toEntity())
    }

    suspend fun deleteProject(id: Long) {
        dao.deleteProjectById(id)
    }

    suspend fun savePrismProfile(profile: PrismProfile): Long {
        return dao.upsertPrismProfile(profile.toEntity())
    }

    suspend fun deletePrismProfile(id: Long) {
        dao.deletePrismProfileById(id)
    }

    private fun ProjectEntity.toDomain(): VideoProject {
        val clips = runCatching { clipsAdapter.fromJson(clipsJson) }.getOrNull().orEmpty()
        val overlays = runCatching { overlaysAdapter.fromJson(overlaysJson) }.getOrNull().orEmpty()
        val pip = pipJson?.let { runCatching { pipAdapter.fromJson(it) }.getOrNull() }
        val bgm = bgmJson?.let { runCatching { bgmAdapter.fromJson(it) }.getOrNull() }
        val sfx = runCatching { sfxAdapter.fromJson(sfxJson) }.getOrNull().orEmpty()
        val chroma = chromaKeyJson?.let { runCatching { chromaKeyAdapter.fromJson(it) }.getOrNull() } ?: ChromaKeySettings()
        return VideoProject(
            id = id,
            title = title,
            aspectRatio = AspectRatioOption.fromId(aspectRatioId),
            filterPreset = VideoFilterPreset.fromId(filterPresetId),
            backgroundStyle = CanvasBackgroundStyle.fromId(backgroundStyleId),
            musicVolume = musicVolume,
            masterMute = masterMute,
            clips = clips,
            overlays = overlays,
            pipOverlay = pip,
            bgmTrack = bgm,
            soundEffects = sfx,
            chromaKey = chroma,
            linkedPrismScene = linkedPrismScene,
            updatedAtMs = updatedAtMs
        )
    }

    private fun VideoProject.toEntity(): ProjectEntity {
        return ProjectEntity(
            id = id,
            title = title,
            aspectRatioId = aspectRatio.id,
            filterPresetId = filterPreset.id,
            backgroundStyleId = backgroundStyle.id,
            musicVolume = musicVolume,
            masterMute = masterMute,
            clipsJson = clipsAdapter.toJson(clips),
            overlaysJson = overlaysAdapter.toJson(overlays),
            pipJson = pipOverlay?.let { pipAdapter.toJson(it) },
            bgmJson = bgmTrack?.let { bgmAdapter.toJson(it) },
            sfxJson = sfxAdapter.toJson(soundEffects),
            chromaKeyJson = chromaKeyAdapter.toJson(chromaKey),
            linkedPrismScene = linkedPrismScene,
            updatedAtMs = updatedAtMs
        )
    }

    private fun PrismProfileEntity.toDomain(): PrismProfile = PrismProfile(
        id = id,
        name = name,
        host = host,
        port = port,
        password = password,
        defaultMediaSource = defaultMediaSource,
        defaultTextSource = defaultTextSource,
        lastConnectedMs = lastConnectedMs
    )

    private fun PrismProfile.toEntity(): PrismProfileEntity = PrismProfileEntity(
        id = id,
        name = name,
        host = host,
        port = port,
        password = password,
        defaultMediaSource = defaultMediaSource,
        defaultTextSource = defaultTextSource,
        lastConnectedMs = lastConnectedMs
    )
}
