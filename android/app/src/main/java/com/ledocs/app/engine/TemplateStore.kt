package com.ledocs.app.engine

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class DocTemplate(val id: String, val name: String, val category: String, val fields: List<String>, val body: String)

class TemplateStore(context: Context) {
    private val file = File(context.filesDir, "templates.json")

    fun defaults(): List<DocTemplate> = listOf(
        DocTemplate("tpl_invoice", "Invoice / Faktur", "Bisnis", listOf("Nomor", "Tanggal", "Klien", "Alamat Klien", "Item", "Subtotal", "Pajak", "Total"), "# INVOICE\nNomor: {{Nomor}}\nTanggal: {{Tanggal}}\n\nKepada:\n{{Klien}}\n{{Alamat Klien}}\n\n## Rincian\n{{Item}}\n\nSubtotal: {{Subtotal}}\nPajak: {{Pajak}}\nTotal: {{Total}}"),
        DocTemplate("tpl_receipt", "Kwitansi", "Bisnis", listOf("Nomor", "Tanggal", "Penerima", "Jumlah", "Untuk Pembayaran", "Tempat"), "# KWITANSI\nNo: {{Nomor}}\nTanggal: {{Tanggal}}\n\nTelah diterima dari: {{Penerima}}\nJumlah: {{Jumlah}}\nUntuk pembayaran: {{Untuk Pembayaran}}\n\n{{Tempat}}, {{Tanggal}}\n\n(____________________)"),
        DocTemplate("tpl_letter", "Surat Resmi", "Umum", listOf("Kota Tanggal", "Nomor", "Perihal", "Penerima", "Isi Surat", "Pengirim", "Jabatan"), "{{Kota Tanggal}}\nNomor: {{Nomor}}\nPerihal: {{Perihal}}\n\nKepada Yth.\n{{Penerima}}\n\nDengan hormat,\n\n{{Isi Surat}}\n\nHormat kami,\n\n{{Pengirim}}\n{{Jabatan}}"),
        DocTemplate("tpl_surat_keterangan", "Surat Keterangan", "Umum", listOf("Nomor", "Tanggal", "Instansi", "Nama", "NIK/NIP", "Keterangan", "Penandatangan", "Jabatan"), "# SURAT KETERANGAN\nNomor: {{Nomor}}\n\nYang bertanda tangan di bawah ini, {{Instansi}}, menerangkan bahwa:\n\nNama: {{Nama}}\nNIK/NIP: {{NIK/NIP}}\n\n{{Keterangan}}\n\nDemikian surat keterangan ini dibuat untuk dipergunakan sebagaimana mestinya.\n\n{{Tanggal}}\n\n{{Penandatangan}}\n{{Jabatan}}"),
        DocTemplate("tpl_proposal", "Proposal Kegiatan", "Proposal", listOf("Judul", "Penyelenggara", "Tanggal", "Latar Belakang", "Tujuan", "Sasaran", "Rencana Kegiatan", "Jadwal", "Anggaran", "Penutup"), "# PROPOSAL KEGIATAN\n## {{Judul}}\nPenyelenggara: {{Penyelenggara}}\nTanggal: {{Tanggal}}\n\n## 1. Latar Belakang\n{{Latar Belakang}}\n\n## 2. Tujuan\n{{Tujuan}}\n\n## 3. Sasaran\n{{Sasaran}}\n\n## 4. Rencana Kegiatan\n{{Rencana Kegiatan}}\n\n## 5. Jadwal\n{{Jadwal}}\n\n## 6. Anggaran\n{{Anggaran}}\n\n## 7. Penutup\n{{Penutup}}"),
        DocTemplate("tpl_proposal_bisnis", "Proposal Bisnis", "Proposal", listOf("Nama Proyek", "Perusahaan/Klien", "Tanggal", "Ringkasan Eksekutif", "Masalah", "Solusi", "Ruang Lingkup", "Timeline", "Biaya", "Kontak"), "# PROPOSAL BISNIS\n## {{Nama Proyek}}\nUntuk: {{Perusahaan/Klien}}\nTanggal: {{Tanggal}}\n\n## Ringkasan Eksekutif\n{{Ringkasan Eksekutif}}\n\n## Masalah\n{{Masalah}}\n\n## Solusi yang Ditawarkan\n{{Solusi}}\n\n## Ruang Lingkup\n{{Ruang Lingkup}}\n\n## Timeline\n{{Timeline}}\n\n## Estimasi Biaya\n{{Biaya}}\n\n## Kontak\n{{Kontak}}"),
        DocTemplate("tpl_report", "Laporan Singkat", "Laporan", listOf("Judul", "Tanggal", "Pembuat", "Ringkasan", "Detail", "Kesimpulan"), "# {{Judul}}\nTanggal: {{Tanggal}}\nPembuat: {{Pembuat}}\n\n## Ringkasan\n{{Ringkasan}}\n\n## Detail\n{{Detail}}\n\n## Kesimpulan\n{{Kesimpulan}}"),
        DocTemplate("tpl_report_formal", "Laporan Formal", "Laporan", listOf("Judul", "Periode", "Tanggal", "Penyusun", "Ringkasan Eksekutif", "Latar Belakang", "Metodologi/Proses", "Temuan", "Rekomendasi", "Lampiran"), "# LAPORAN {{Judul}}\nPeriode: {{Periode}}\nTanggal: {{Tanggal}}\nDisusun oleh: {{Penyusun}}\n\n## Ringkasan Eksekutif\n{{Ringkasan Eksekutif}}\n\n## Latar Belakang\n{{Latar Belakang}}\n\n## Metodologi / Proses\n{{Metodologi/Proses}}\n\n## Temuan\n{{Temuan}}\n\n## Rekomendasi\n{{Rekomendasi}}\n\n## Lampiran\n{{Lampiran}}"),
        DocTemplate("tpl_laporan_praktikum", "Laporan Praktikum", "Laporan", listOf("Judul Praktikum", "Mata Kuliah", "Nama", "NIM", "Tanggal", "Tujuan", "Alat dan Bahan", "Langkah Kerja", "Hasil dan Pembahasan", "Kesimpulan"), "# LAPORAN PRAKTIKUM\n## {{Judul Praktikum}}\nMata Kuliah: {{Mata Kuliah}}\nNama: {{Nama}}\nNIM: {{NIM}}\nTanggal: {{Tanggal}}\n\n## Tujuan\n{{Tujuan}}\n\n## Alat dan Bahan\n{{Alat dan Bahan}}\n\n## Langkah Kerja\n{{Langkah Kerja}}\n\n## Hasil dan Pembahasan\n{{Hasil dan Pembahasan}}\n\n## Kesimpulan\n{{Kesimpulan}}"),
        DocTemplate("tpl_notulen", "Notulen Rapat", "Rapat", listOf("Judul Rapat", "Tanggal", "Waktu", "Tempat", "Peserta", "Agenda", "Pembahasan", "Keputusan", "Tindak Lanjut", "Notulis"), "# NOTULEN RAPAT\n{{Judul Rapat}}\n\nTanggal: {{Tanggal}}\nWaktu: {{Waktu}}\nTempat: {{Tempat}}\nPeserta: {{Peserta}}\nNotulis: {{Notulis}}\n\n## Agenda\n{{Agenda}}\n\n## Pembahasan\n{{Pembahasan}}\n\n## Keputusan\n{{Keputusan}}\n\n## Tindak Lanjut\n{{Tindak Lanjut}}"),
        DocTemplate("tpl_mou", "Nota Kesepahaman (MoU)", "Legal", listOf("Nomor", "Tanggal", "Pihak Pertama", "Pihak Kedua", "Tujuan", "Ruang Lingkup", "Jangka Waktu", "Ketentuan Lain"), "# NOTA KESEPAHAMAN\nNomor: {{Nomor}}\nTanggal: {{Tanggal}}\n\nPihak Pertama: {{Pihak Pertama}}\nPihak Kedua: {{Pihak Kedua}}\n\n## Tujuan\n{{Tujuan}}\n\n## Ruang Lingkup\n{{Ruang Lingkup}}\n\n## Jangka Waktu\n{{Jangka Waktu}}\n\n## Ketentuan Lain\n{{Ketentuan Lain}}\n\nPihak Pertama\t\t\tPihak Kedua\n\n(________________)\t\t(________________)"),
        DocTemplate("tpl_cv", "Curriculum Vitae", "Pribadi", listOf("Nama", "Alamat", "Email", "Telepon", "Ringkasan", "Pendidikan", "Pengalaman Kerja", "Keahlian", "Sertifikat"), "# {{Nama}}\n{{Alamat}} | {{Email}} | {{Telepon}}\n\n## Ringkasan Profesional\n{{Ringkasan}}\n\n## Pendidikan\n{{Pendidikan}}\n\n## Pengalaman Kerja\n{{Pengalaman Kerja}}\n\n## Keahlian\n{{Keahlian}}\n\n## Sertifikat\n{{Sertifikat}}"),
        DocTemplate("tpl_surat_lamaran", "Surat Lamaran Kerja", "Pribadi", listOf("Kota Tanggal", "Penerima", "Perusahaan", "Posisi", "Sumber Lowongan", "Perkenalan", "Kualifikasi", "Penutup", "Nama"), "{{Kota Tanggal}}\n\nKepada Yth.\n{{Penerima}}\n{{Perusahaan}}\n\nDengan hormat,\n\nSaya menulis untuk melamar posisi {{Posisi}} yang saya ketahui dari {{Sumber Lowongan}}.\n\n{{Perkenalan}}\n\n{{Kualifikasi}}\n\n{{Penutup}}\n\nHormat saya,\n\n{{Nama}}"),
        DocTemplate("tpl_kontrak_sederhana", "Perjanjian Sederhana", "Legal", listOf("Nomor", "Tanggal", "Pihak A", "Pihak B", "Objek Perjanjian", "Hak dan Kewajiban", "Nilai/Jangka Waktu", "Penyelesaian Sengketa"), "# PERJANJIAN\nNomor: {{Nomor}}\nPada tanggal {{Tanggal}}\n\nPihak A: {{Pihak A}}\nPihak B: {{Pihak B}}\n\n## Objek Perjanjian\n{{Objek Perjanjian}}\n\n## Hak dan Kewajiban\n{{Hak dan Kewajiban}}\n\n## Nilai / Jangka Waktu\n{{Nilai/Jangka Waktu}}\n\n## Penyelesaian Sengketa\n{{Penyelesaian Sengketa}}\n\nPihak A\t\t\tPihak B\n\n(________________)\t\t(________________)")
    )

    fun load(): List<DocTemplate> {
        val base = defaults().toMutableList()
        if (!file.exists()) return base
        val custom = runCatching {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                DocTemplate(o.optString("id", UUID.randomUUID().toString()), o.optString("name"), o.optString("category","custom"), o.optJSONArray("fields")?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList(), o.optString("body"))
            }
        }.getOrDefault(emptyList())
        return base + custom
    }

    fun saveCustom(list: List<DocTemplate>) {
        val arr = JSONArray()
        list.filter { !it.id.startsWith("tpl_") }.forEach { t ->
            arr.put(JSONObject().put("id", t.id).put("name", t.name).put("category", t.category).put("fields", JSONArray(t.fields)).put("body", t.body))
        }
        file.writeText(arr.toString())
    }

    fun render(t: DocTemplate, values: Map<String, String>): String {
        var out = t.body
        for ((k, v) in values) out = out.replace("{{$k}}", v)
        return out.replace(Regex("\\{\\{[^}]+\\}\\}"), "")
    }
}
