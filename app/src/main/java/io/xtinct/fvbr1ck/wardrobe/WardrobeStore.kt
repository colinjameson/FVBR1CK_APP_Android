package io.xtinct.fvbr1ck.wardrobe

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import io.xtinct.fvbr1ck.models.Catalog
import io.xtinct.fvbr1ck.models.FabricType
import io.xtinct.fvbr1ck.models.Garment
import io.xtinct.fvbr1ck.models.GarmentCategory
import io.xtinct.fvbr1ck.models.SavedLook
import io.xtinct.fvbr1ck.models.Outfit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.json.JSONArray
import org.json.JSONObject

/**
 * Wardrobe persistence layer. Mirrors iOS `WardrobeStore.swift`.
 *
 * Items are kept in a Room table; the in-memory cache (`garments`)
 * drives the SwiftUI-equivalent Compose UI.
 */
@Entity(tableName = "garments")
data class GarmentEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "category") val category: String,
    @ColumnInfo(name = "fabric_type") val fabricType: String,
    @ColumnInfo(name = "color_hex") val colorHex: String,
    @ColumnInfo(name = "color_name") val colorName: String,
    @ColumnInfo(name = "size") val size: String?,
    @ColumnInfo(name = "tags") val tags: String, // JSON array
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
) {
    fun toModel(): Garment = Garment(
        id = id,
        name = name,
        category = GarmentCategory.valueOf(category),
        fabricType = FabricType.valueOf(fabricType),
        colorHex = colorHex,
        colorName = colorName,
        size = size,
        tags = JSONArray(tags).let { arr -> (0 until arr.length()).map { arr.getString(it) } },
        createdAt = java.util.Date(createdAt),
        updatedAt = java.util.Date(updatedAt)
    )

    companion object {
        fun fromModel(g: Garment): GarmentEntity {
            val tagJson = JSONArray().apply { g.tags.forEach { put(it) } }.toString()
            return GarmentEntity(
                id = g.id, name = g.name, category = g.category.name, fabricType = g.fabricType.name,
                colorHex = g.colorHex, colorName = g.colorName, size = g.size, tags = tagJson,
                createdAt = g.createdAt.time, updatedAt = g.updatedAt.time
            )
        }
    }
}

@Entity(tableName = "saved_looks")
data class SavedLookEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "outfit_json") val outfitJson: String,
    @ColumnInfo(name = "saved_at") val savedAt: Long
) {
    fun toModel(): SavedLook {
        val arr = JSONObject(outfitJson)
        val items = arr.getJSONArray("items")
        val outfit = Outfit(items = (0 until items.length()).map { i ->
            val o = items.getJSONObject(i)
            Garment(
                id = o.getString("id"),
                name = o.getString("name"),
                category = GarmentCategory.valueOf(o.getString("category")),
                fabricType = FabricType.valueOf(o.getString("fabricType")),
                colorHex = o.getString("colorHex"),
                colorName = o.getString("colorName"),
                size = if (o.isNull("size")) null else o.getString("size"),
                tags = o.getJSONArray("tags").let { a -> (0 until a.length()).map { a.getString(it) } },
                createdAt = java.util.Date(o.getLong("createdAt")),
                updatedAt = java.util.Date(o.getLong("updatedAt"))
            )
        })
        return SavedLook(name = name, outfit = outfit, savedAt = java.util.Date(savedAt))
    }

    companion object {
        fun fromModel(s: SavedLook): SavedLookEntity {
            val items = JSONArray()
            s.outfit.items.forEach { g ->
                items.put(JSONObject().apply {
                    put("id", g.id)
                    put("name", g.name)
                    put("category", g.category.name)
                    put("fabricType", g.fabricType.name)
                    put("colorHex", g.colorHex)
                    put("colorName", g.colorName)
                    put("size", g.size)
                    put("tags", JSONArray(g.tags))
                    put("createdAt", g.createdAt.time)
                    put("updatedAt", g.updatedAt.time)
                })
            }
            val obj = JSONObject().apply { put("items", items) }
            return SavedLookEntity(
                id = s.name, name = s.name, outfitJson = obj.toString(),
                savedAt = s.savedAt.time
            )
        }
    }
}

@Dao
interface WardrobeDao {
    @Query("SELECT * FROM garments ORDER BY updated_at DESC")
    fun observeAll(): Flow<List<GarmentEntity>>

    @Query("SELECT * FROM garments")
    suspend fun loadAll(): List<GarmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(g: GarmentEntity)

    @Query("DELETE FROM garments WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT * FROM saved_looks ORDER BY saved_at DESC")
    fun observeLooks(): Flow<List<SavedLookEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLook(s: SavedLookEntity)

    @Query("DELETE FROM saved_looks WHERE id = :id")
    suspend fun deleteLook(id: String)
}

interface WardrobeStoreShim {
    val garments: StateFlow<List<Garment>>
    val savedLooks: StateFlow<List<SavedLook>>
    suspend fun load()
    suspend fun add(g: Garment)
    suspend fun remove(id: String)
    suspend fun saveLook(s: SavedLook)
    suspend fun deleteLook(id: String)
}

@Database(
    entities = [GarmentEntity::class, SavedLookEntity::class],
    version = 1,
    exportSchema = false
)
abstract class WardrobeDatabase : RoomDatabase() {
    abstract fun dao(): WardrobeDao
}

class WardrobeStore(private val dao: WardrobeDao) : WardrobeStoreShim {
    private val _garments = MutableStateFlow<List<Garment>>(emptyList())
    override val garments: StateFlow<List<Garment>> = _garments.asStateFlow()

    override val savedLooks: StateFlow<List<SavedLook>> =
        dao.observeLooks()
            .map { rows -> rows.map { it.toModel() } }
            .stateIn(
                scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
                started = SharingStarted.Eagerly,
                initialValue = emptyList()
            )

    override suspend fun load() {
        val existing = dao.loadAll()
        if (existing.isEmpty()) {
            Catalog.default.forEach { dao.upsert(GarmentEntity.fromModel(it)) }
        }
        _garments.value = dao.loadAll().map { it.toModel() }
    }

    override suspend fun add(g: Garment) {
        dao.upsert(GarmentEntity.fromModel(g))
        _garments.value = dao.loadAll().map { it.toModel() }
    }

    override suspend fun remove(id: String) {
        dao.delete(id)
        _garments.value = dao.loadAll().map { it.toModel() }
    }

    override suspend fun saveLook(s: SavedLook) {
        dao.upsertLook(SavedLookEntity.fromModel(s))
    }

    override suspend fun deleteLook(id: String) {
        dao.deleteLook(id)
    }

    companion object {
        fun build(context: Context): WardrobeStore {
            val db = Room.databaseBuilder(
                context.applicationContext,
                WardrobeDatabase::class.java,
                "wardrobe.db"
            ).build()
            return WardrobeStore(db.dao())
        }
    }
}
