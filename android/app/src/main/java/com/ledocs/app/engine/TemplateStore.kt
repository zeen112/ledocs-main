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
        DocTemplate("tpl_invoice", "Invoice", "business", listOf("Nomor", "Tanggal", "Klien", "Item", "Total"), "# Invoice\nNomor: {{Nomor}}\nTanggal: {{Tanggal}}\nKlien: {{Klien}}\n\nItem:\n{{Item}}\n\nTotal: {{Total}}"),
        DocTemplate("tpl_receipt", "Kwitansi", "business", listOf("Nomor", "Tanggal", "Penerima", "Jumlah", "Keterangan"), "# Kwitansi\nNomor: {{Nomor}}\nTanggal: {{Tanggal}}\nDiterima dari: {{Penerima}}\nJumlah: {{Jumlah}}\nUntuk: {{Keterangan}}"),
        DocTemplate("tpl_letter", "Surat Resmi", "general", listOf("Tanggal", "Penerima", "Subjek", "Isi", "Pengirim"), "{{Tanggal}}\n\nKepada: {{Penerima}}\nSubjek: {{Subjek}}\n\n{{Isi}}\n\nHormat,\n{{Pengirim}}"),
        DocTemplate("tpl_meeting", "Notulen Rapat", "meeting", listOf("Tanggal", "Peserta", "Agenda", "Keputusan"), "# Notulen Rapat\nTanggal: {{Tanggal}}\nPeserta: {{Peserta}}\n\nAgenda:\n{{Agenda}}\n\nKeputusan:\n{{Keputusan}}"),
        DocTemplate("tpl_report", "Laporan", "general", listOf("Judul", "Tanggal", "Ringkasan", "Detail"), "# {{Judul}}\nTanggal: {{Tanggal}}\n\n## Ringkasan\n{{Ringkasan}}\n\n## Detail\n{{Detail}}"),
        DocTemplate("tpl_proposal", "Proposal Kegiatan", "proposal", listOf("Judul", "Tanggal", "Latar Belakang", "Tujuan", "Kegiatan", "Jadwal", "Anggaran", "Penutup"), "# PROPOSAL {{Judul}}\nTanggal: {{Tanggal}}\n\n## Latar Belakang\n{{Latar Belakang}}\n\n## Tujuan\n{{Tujuan}}\n\n## Rencana Kegiatan\n{{Kegiatan}}\n\n## Jadwal\n{{Jadwal}}\n\n## Anggaran\n{{Anggaran}}\n\n## Penutup\n{{Penutup}}"),
        DocTemplate("tpl_report_formal", "Laporan Formal", "report", listOf("Judul", "Periode", "Tanggal", "Penyusun", "Ringkasan Eksekutif", "Temuan", "Rekomendasi", "Lampiran"), "# LAPORAN {{Judul}}\nPeriode: {{Periode}}\nTanggal: {{Tanggal}}\nDisusun oleh: {{Penyusun}}\n\n## Ringkasan Eksekutif\n{{Ringkasan Eksekutif}}\n\n## Temuan\n{{Temuan}}\n\n## Rekomendasi\n{{Rekomendasi}}\n\n## Lampiran\n{{Lampiran}}"),
        DocTemplate("tpl_cv", "Curriculum Vitae", "personal", listOf("Nama", "Alamat", "Email", "Telepon", "Pendidikan", "Pengalaman", "Keahlian"), "# {{Nama}}\n{{Alamat}}\n{{Email}} · {{Telepon}}\n\n## Pendidikan\n{{Pendidikan}}\n\n## Pengalaman\n{{Pengalaman}}\n\n## Keahlian\n{{Keahlian}}"),
        DocTemplate("tpl_surat_keterangan", "Surat Keterangan", "general", listOf("Nomor", "Tanggal", "Yang Bertanda Tangan", "Nama", "Keterangan", "Penandatangan"), "SURAT KETERANGAN\nNomor: {{Nomor}}\n\n{{Tanggal}}\n\nYang bertanda tangan di bawah ini:\n{{Yang Bertanda Tangan}}\n\ndengan ini menerangkan bahwa:\n{{Nama}}\n\n{{Keterangan}}\n\nDemikian surat keterangan ini dibuat untuk dipergunakan sebagaimana mestinya.\n\n{{Penandatangan}}"),
        DocTemplate("tpl_notulen", "Notulen Rapat", "meeting", listOf("Judul Rapat", "Tanggal", "Waktu", "Peserta", "Agenda", "Pembahasan", "Keputusan", "Tindak Lanjut"), "# NOTULEN RAPAT\n{{Judul Rapat}}\nTanggal: {{Tanggal}} · Waktu: {{Waktu}}\nPeserta: {{Peserta}}\n\n## Agenda\n{{Agenda}}\n\n## Pembahasan\n{{Pembahasan}}\n\n## Keputusan\n{{Keputusan}}\n\n## Tindak Lanjut\n{{Tindak Lanjut}}")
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
