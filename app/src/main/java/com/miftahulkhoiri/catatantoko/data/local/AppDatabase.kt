package com.miftahulkhoiri.catatantoko.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BarangEntity::class,
        BahanEntity::class,
        ProduksiBahanEntity::class,
        ProduksiEntity::class,
        ProduksiBiayaEntity::class,
        PengeluaranEntity::class,
        PenjualanEntity::class,
        PenjualanItemEntity::class,
        JualanRombongEntity::class,
        JualanRombongItemEntity::class,
        PemakaianEntity::class,
    ],
    version = 11,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun barangDao(): BarangDao
    abstract fun bahanDao(): BahanDao
    abstract fun produksiDao(): ProduksiDao
    abstract fun pengeluaranDao(): PengeluaranDao
    abstract fun penjualanDao(): PenjualanDao
    abstract fun rombongDao(): RombongDao
    abstract fun pemakaianDao(): PemakaianDao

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
                    .addMigrations(MIGRASI_3_4, MIGRASI_4_5, MIGRASI_5_6, MIGRASI_6_7, MIGRASI_7_8, MIGRASI_8_9, MIGRASI_9_10, MIGRASI_10_11)
                    .build().also { instance = it }
            }

        /**
         * v0.1.x -> v0.2: daftar bahan + stok bahan + bahan yang dipakai produksi.
         * Belanja bahan lama otomatis dimasukkan ke daftar bahan (dikelompokkan per nama).
         */
        val MIGRASI_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `bahan` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`nama` TEXT NOT NULL, `satuan` TEXT NOT NULL, `hargaTerakhir` INTEGER NOT NULL, " +
                        "`stokAwal` REAL NOT NULL, `dibuatPada` INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `produksi_bahan` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`produksiId` INTEGER NOT NULL, `bahanId` INTEGER, `nama` TEXT NOT NULL, " +
                        "`jumlah` REAL NOT NULL, `hargaSatuan` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`produksiId`) REFERENCES `produksi`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_produksi_bahan_produksiId` ON `produksi_bahan` (`produksiId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_produksi_bahan_bahanId` ON `produksi_bahan` (`bahanId`)")
                db.execSQL("ALTER TABLE `pengeluaran` ADD COLUMN `bahanId` INTEGER")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pengeluaran_bahanId` ON `pengeluaran` (`bahanId`)")

                isiBahanDariBelanja(db)
            }
        }

        /** v0.2.x -> v0.3: catatan total pendapatan harian tanpa rincian barang. */
        val MIGRASI_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `penjualan` ADD COLUMN `totalManual` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** v0.3 -> v0.4: jualan rombong (barang dibawa, sisa, setoran). */
        val MIGRASI_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `jualan_rombong` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`tanggal` INTEGER NOT NULL, `rombong` TEXT NOT NULL, `selesai` INTEGER NOT NULL, " +
                        "`setoran` INTEGER NOT NULL, `catatan` TEXT NOT NULL)",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_jualan_rombong_tanggal` ON `jualan_rombong` (`tanggal`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `jualan_rombong_item` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`jualanId` INTEGER NOT NULL, `barangId` INTEGER NOT NULL, `dibawa` REAL NOT NULL, " +
                        "`sisa` REAL NOT NULL, `hargaJual` INTEGER NOT NULL, `hargaModal` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`jualanId`) REFERENCES `jualan_rombong`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                        "FOREIGN KEY(`barangId`) REFERENCES `barang`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_jualan_rombong_item_jualanId` ON `jualan_rombong_item` (`jualanId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_jualan_rombong_item_barangId` ON `jualan_rombong_item` (`barangId`)")
            }
        }

        /** v0.4 -> v0.5: produksi bisa disimpan dulu (belum selesai). */
        val MIGRASI_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `produksi` ADD COLUMN `draft` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** v0.5 -> v0.6: simpan total belanja yang dibayar (tanpa selisih pembulatan). */
        val MIGRASI_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `pengeluaran` ADD COLUMN `totalBayar` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * v0.7 -> v0.8: produksi bisa menghasilkan bahan setengah jadi, dan bahan bisa ditakar per gram.
         * Tabel produksi dibuat ulang karena barangId sekarang boleh kosong. Foreign key belum aktif
         * selama migrasi (Room mengaktifkannya di onOpen), jadi rincian produksi tidak ikut terhapus.
         */
        val MIGRASI_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `bahan` ADD COLUMN `isiGram` REAL NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `bahan` ADD COLUMN `setengahJadi` INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "CREATE TABLE `produksi_baru` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`tanggal` INTEGER NOT NULL, `barangId` INTEGER, `hasil` REAL NOT NULL, " +
                        "`catatan` TEXT NOT NULL, `draft` INTEGER NOT NULL, `hasilBahanId` INTEGER, " +
                        "FOREIGN KEY(`barangId`) REFERENCES `barang`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , " +
                        "FOREIGN KEY(`hasilBahanId`) REFERENCES `bahan`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )",
                )
                db.execSQL(
                    "INSERT INTO `produksi_baru` (`id`, `tanggal`, `barangId`, `hasil`, `catatan`, `draft`) " +
                        "SELECT `id`, `tanggal`, `barangId`, `hasil`, `catatan`, `draft` FROM `produksi`",
                )
                db.execSQL("DROP TABLE `produksi`")
                db.execSQL("ALTER TABLE `produksi_baru` RENAME TO `produksi`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_produksi_barangId` ON `produksi` (`barangId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_produksi_tanggal` ON `produksi` (`tanggal`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_produksi_hasilBahanId` ON `produksi` (`hasilBahanId`)")
            }
        }

        /** v0.8 -> v0.9: jumlah komposisi (resep) yang dibuat dalam satu produksi. */
        val MIGRASI_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `produksi` ADD COLUMN `kali` REAL NOT NULL DEFAULT 1")
            }
        }

        /** v0.6 -> v0.7: catatan pemakaian bahan harian (tanpa produksi). */
        val MIGRASI_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `pemakaian` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`tanggal` INTEGER NOT NULL, `bahanId` INTEGER, `nama` TEXT NOT NULL, `jumlah` REAL NOT NULL, " +
                        "`hargaSatuan` INTEGER NOT NULL, `catatan` TEXT NOT NULL)",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pemakaian_tanggal` ON `pemakaian` (`tanggal`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pemakaian_bahanId` ON `pemakaian` (`bahanId`)")
            }
        }

        /** Belanja bahan yang belum terhubung -> daftar bahan (dikelompokkan per nama). */
        fun isiBahanDariBelanja(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                INSERT INTO bahan (nama, satuan, hargaTerakhir, stokAwal, dibuatPada)
                SELECT TRIM(p.nama), 'pcs',
                       (SELECT p2.hargaSatuan FROM pengeluaran p2
                        WHERE p2.kategori = 'bahan' AND LOWER(TRIM(p2.nama)) = LOWER(TRIM(p.nama))
                        ORDER BY p2.tanggal DESC, p2.id DESC LIMIT 1),
                       0, MIN(p.tanggal)
                FROM pengeluaran p
                WHERE p.kategori = 'bahan' AND p.bahanId IS NULL AND TRIM(p.nama) != ''
                  AND NOT EXISTS (SELECT 1 FROM bahan x WHERE LOWER(x.nama) = LOWER(TRIM(p.nama)))
                GROUP BY LOWER(TRIM(p.nama))
                """.trimIndent(),
            )
            db.execSQL(
                """
                UPDATE pengeluaran SET bahanId =
                    (SELECT b.id FROM bahan b WHERE LOWER(b.nama) = LOWER(TRIM(pengeluaran.nama)) LIMIT 1)
                WHERE kategori = 'bahan' AND bahanId IS NULL
                """.trimIndent(),
            )
        }
    }
}
