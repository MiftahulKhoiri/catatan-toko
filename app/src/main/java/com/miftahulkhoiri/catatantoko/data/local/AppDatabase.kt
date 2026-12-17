package com.miftahulkhoiri.catatantoko.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        BarangEntity::class,
        ProduksiEntity::class,
        ProduksiBiayaEntity::class,
        PengeluaranEntity::class,
        PenjualanEntity::class,
        PenjualanItemEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun barangDao(): BarangDao
    abstract fun produksiDao(): ProduksiDao
    abstract fun pengeluaranDao(): PengeluaranDao
    abstract fun penjualanDao(): PenjualanDao

    companion object {
        private const val NAMA_DATABASE = "catatan_toko.db"

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    NAMA_DATABASE,
                )
                    // Versi 1-2 hanya APK uji coba awal, aman dibuat ulang.
                    // Mulai rilis v0.1 wajib memakai Migration.
                    .fallbackToDestructiveMigrationFrom(true, 1, 2)
                    .build().also { instance = it }
            }

    }
}
