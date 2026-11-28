package com.wabulk.sender.data.locale

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.wabulk.sender.domain.personal.Relationship

/** Copy for the optional "personal message per contact" feature (Settings switch, context, templates, review). */
interface PersonalTexts {
    val settingTitle: String
    val settingCaption: String

    // Relationship labels on contacts and their short composer tab names
    val oldFriend: String
    val network: String
    val prospect: String
    val noRelationship: String
    val tabGeneral: String
    val tabOldFriend: String
    val tabNetwork: String
    val tabProspect: String

    val addContext: String
    val templatesTitle: String
    val templatesCaption: String
    val tabCount: (Int) -> String
    val emptyTabFallback: String

    // "Isi konteks" screen
    val fillContext: String
    val fillTitle: String
    val progress: (Int, Int) -> String
    val onlyEmpty: String
    val relationship: String
    val contextLabel: String
    val contextHint: String
    val skip: String
    val saveNext: String
    val done: String
    val calledAs: (String) -> String
    val allFilled: String

    // "Tinjau per orang" screen
    val reviewTitle: String
    val reviewSummary: (Int, Int) -> String
    val filterAll: String
    val filterCheck: String
    val filterSkipped: String
    val edited: String
    val emptyContext: String
    val skipPerson: (String) -> String
    val unskipPerson: (String) -> String
    val editPerson: String
    val delaysStay: String
    val sendTo: (Int) -> String
    val nothingHere: String
    val close: String

    // Edit one person
    val editTitle: (String) -> String
    val saveToContact: String
    val messageLabel: String
    val bubble: (Int) -> String
    val resetToTemplate: String
    val preview: String
    val cancel: String
    val save: String
    val exportCsv: String
    val exported: (Int) -> String

    fun relationshipLabel(code: String): String = when (code) {
        Relationship.OLD_FRIEND -> oldFriend
        Relationship.NETWORK -> network
        Relationship.PROSPECT -> prospect
        else -> noRelationship
    }

    fun tabLabel(code: String): String = when (code) {
        Relationship.OLD_FRIEND -> tabOldFriend
        Relationship.NETWORK -> tabNetwork
        Relationship.PROSPECT -> tabProspect
        else -> tabGeneral
    }
}

object IndonesianPersonalTexts : PersonalTexts {
    override val settingTitle = "Pesan personal per kontak"
    override val settingCaption = "Tambah konteks tiap orang, template per hubungan, dan tinjau sebelum kirim."

    override val oldFriend = "Kenalan lama"
    override val network = "Relasi"
    override val prospect = "Calon pelanggan"
    override val noRelationship = "Belum dipilih"
    override val tabGeneral = "Umum"
    override val tabOldFriend = "Kenalan lama"
    override val tabNetwork = "Relasi"
    override val tabProspect = "Pelanggan"

    override val addContext = "+ Konteks"
    override val templatesTitle = "Template per jenis hubungan"
    override val templatesCaption = "Tab kosong atau kontak tanpa hubungan memakai Umum."
    override val tabCount = { n: Int -> "$n orang" }
    override val emptyTabFallback = "Tab ini masih kosong, jadi orangnya menerima pesan Umum."

    override val fillContext = "Isi konteks"
    override val fillTitle = "Isi konteks"
    override val progress = { i: Int, n: Int -> "$i / $n" }
    override val onlyEmpty = "Konteks masih kosong"
    override val relationship = "Hubungan"
    override val contextLabel = "Konteks"
    override val contextHint = "Misalnya: teman kuliah, terakhir ketemu di nikahan Rina"
    override val skip = "Lewati"
    override val saveNext = "Simpan & lanjut"
    override val done = "Selesai"
    override val calledAs = { nick: String -> "Dipanggil $nick" }
    override val allFilled = "Semua kontak di sini sudah punya konteks."

    override val reviewTitle = "Tinjau per orang"
    override val reviewSummary = { ready: Int, check: Int -> "$ready siap · $check perlu dicek" }
    override val filterAll = "Semua"
    override val filterCheck = "Perlu dicek"
    override val filterSkipped = "Dilewati"
    override val edited = "diedit"
    override val emptyContext = "[konteks kosong]"
    override val skipPerson = { name: String -> "Lewati $name" }
    override val unskipPerson = { name: String -> "Kirim lagi ke $name" }
    override val editPerson = "Ubah pesan orang ini"
    override val delaysStay = "Jeda anti-blokir tetap berlaku seperti biasa."
    override val sendTo = { n: Int -> "Kirim ke $n orang" }
    override val nothingHere = "Tidak ada orang di sini."
    override val close = "Tutup"

    override val editTitle = { name: String -> "Ubah untuk $name" }
    override val saveToContact = "Simpan juga ke data kontak"
    override val messageLabel = "Pesan (hanya untuk kiriman ini)"
    override val bubble = { n: Int -> "Balon $n" }
    override val resetToTemplate = "Kembalikan ke template"
    override val preview = "Pratinjau"
    override val cancel = "Batal"
    override val save = "Simpan"
    override val exportCsv = "Ekspor kontak ke CSV"
    override val exported = { n: Int -> "$n kontak diekspor." }
}

object TurkishPersonalTexts : PersonalTexts {
    override val settingTitle = "Kişiye özel mesaj"
    override val settingCaption = "Her kişiye bağlam ekleyin, ilişkiye göre şablon kullanın ve göndermeden önce gözden geçirin."

    override val oldFriend = "Eski tanıdık"
    override val network = "Bağlantı"
    override val prospect = "Potansiyel müşteri"
    override val noRelationship = "Seçilmedi"
    override val tabGeneral = "Genel"
    override val tabOldFriend = "Eski tanıdık"
    override val tabNetwork = "Bağlantı"
    override val tabProspect = "Müşteri"

    override val addContext = "+ Bağlam"
    override val templatesTitle = "İlişki türüne göre şablon"
    override val templatesCaption = "Boş sekme veya ilişkisi olmayan kişi Genel'i kullanır."
    override val tabCount = { n: Int -> "$n kişi" }
    override val emptyTabFallback = "Bu sekme boş, bu kişiler Genel mesajı alır."

    override val fillContext = "Bağlam ekle"
    override val fillTitle = "Bağlam ekle"
    override val progress = { i: Int, n: Int -> "$i / $n" }
    override val onlyEmpty = "Bağlamı boş olanlar"
    override val relationship = "İlişki"
    override val contextLabel = "Bağlam"
    override val contextHint = "Örneğin: üniversiteden arkadaş, en son Rina'nın düğününde görüştük"
    override val skip = "Atla"
    override val saveNext = "Kaydet ve devam"
    override val done = "Bitti"
    override val calledAs = { nick: String -> "Hitap: $nick" }
    override val allFilled = "Buradaki tüm kişilerin bağlamı dolu."

    override val reviewTitle = "Kişi kişi gözden geçir"
    override val reviewSummary = { ready: Int, check: Int -> "$ready hazır · $check kontrol gerekli" }
    override val filterAll = "Tümü"
    override val filterCheck = "Kontrol gerekli"
    override val filterSkipped = "Atlananlar"
    override val edited = "düzenlendi"
    override val emptyContext = "[bağlam boş]"
    override val skipPerson = { name: String -> "$name kişisini atla" }
    override val unskipPerson = { name: String -> "$name kişisine yine gönder" }
    override val editPerson = "Bu kişinin mesajını düzenle"
    override val delaysStay = "Engellenme önleyici beklemeler her zamanki gibi geçerli."
    override val sendTo = { n: Int -> "$n kişiye gönder" }
    override val nothingHere = "Burada kimse yok."
    override val close = "Kapat"

    override val editTitle = { name: String -> "$name için düzenle" }
    override val saveToContact = "Kişi bilgilerine de kaydet"
    override val messageLabel = "Mesaj (yalnızca bu gönderim için)"
    override val bubble = { n: Int -> "$n. balon" }
    override val resetToTemplate = "Şablona geri dön"
    override val preview = "Önizleme"
    override val cancel = "Vazgeç"
    override val save = "Kaydet"
    override val exportCsv = "Kişileri CSV olarak dışa aktar"
    override val exported = { n: Int -> "$n kişi dışa aktarıldı." }
}

@Composable
@ReadOnlyComposable
fun personalTexts(): PersonalTexts = if (isTurkishUi()) TurkishPersonalTexts else IndonesianPersonalTexts
