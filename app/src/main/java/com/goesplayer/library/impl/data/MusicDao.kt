package com.goesplayer.library.impl.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.goesplayer.core.database.library.MusicEntity

@Dao
interface MusicDao {
    @Query("SELECT * FROM music")
    suspend fun getAll(): List<MusicEntity>

    @Query("SELECT * FROM music WHERE musicId = :musicId")
    suspend fun findById(musicId: Long): MusicEntity

    /**
     * Devolve as músicas que existem entre [musicIds], sem ordem garantida; ids que não existem são ignorados.
     * Consulta em blocos porque o SQLite antes do Android 11 aceita no máximo 999 parâmetros.
     */
    @Transaction
    suspend fun findByIds(musicIds: List<Long>): List<MusicEntity> =
        musicIds
            .distinct()
            .chunked(MAX_IDS_PER_QUERY)
            .flatMap { findByIdsChunk(it) }

    @Query("SELECT * FROM music WHERE musicId IN (:musicIds)")
    suspend fun findByIdsChunk(musicIds: List<Long>): List<MusicEntity>

    @Upsert
    suspend fun insertAll(musics: List<MusicEntity>)

    companion object {
        const val MAX_IDS_PER_QUERY = 500
    }
}
