package com.miftahulkhoiri.catatantoko.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [BarangEntity::class, BelanjaEntity::class, PenjualanEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun barangDao(): BarangDao
    abstract fun belanjaDao(): BelanjaDao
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
                    // Versi 1 hanya kerangka kosong (belum ada data nyata),
                    // jadi aman dibuat ulang. Mulai v0.1 wajib pakai Migration.
                    .fallbackToDestructiveMigrationFrom(true, 1)
                    .build().also { instance = it }
            }
    }
}
