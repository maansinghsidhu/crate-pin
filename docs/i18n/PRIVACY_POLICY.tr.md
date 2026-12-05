# KutuPin (CratePin) — Gizlilik Politikası

**Son Güncelleme:** 2026-12-03 · **Paket Kimliği:** `io.appfactory.cratepin`

> **Diller:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | **Türkçe** | [العربية](PRIVACY_POLICY.ar.md)

## 1. Önce Çevrimdışı Depolama
Tüm odalar, saklama kutuları, fotoğraflar, eşya değerlemeleri ve sigorta panoları Room SQLite ve uygulama içi depolamada **%100 yerel olarak cihazınızda** saklanır. Kamera kareleri, QR etiket taramaları ve bilgi etiketi OCR işlemleri telefonunuzdan asla dışarı çıkmaz.

## 2. Sıfır Reklam ve Sıfır İzleyici
KutuPin **reklam SDK'ları**, **davranışsal analitik** veya **üçüncü taraf izleme kütüphaneleri** içermez.

## 3. Açık Kaynak Çevrimdışı Mod (`foss` Sürümü)
Açık kaynaklı `foss` derlemesi (F-Droid, IzzyOnDroid ve GitHub Releases üzerinden dağıtılır) `INTERNET` ve `ACCESS_NETWORK_STATE` izinlerini tamamen kaldırır ve açık kaynaklı Tesseract 5 + ZXing kullanır. Tüm envanter, fotoğraflar, sigorta haritaları ve AES-256-GCM şifreli ZIP yedekleri yalnızca cihazınızda kalır.

## 4. İsteğe Bağlı Bulut Eşitleme (`play` Sürümü)
Hesapla oturum açma tamamen isteğe bağlıdır. Google Play sürümünde Google ile Oturum Açma veya E-posta ve Şifre ile katılmayı seçerseniz, yalnızca kasa üst verileri (oda adları, kutu etiketleri, eşya özetleri, sigorta çizelgeleri ve özet sayılar — asla kutu fotoğrafları veya fatura bilgileri değil) doğrulanmış kullanıcı kimliğinize bağlı yalıtılmış KutuPin kiracı veritabanına (`crate-pin` Firestore veritabanı) eşitlenir.

## 5. Şifreli Yedekler ve Veri Kontrolü
Verilerinizin tam mülkiyeti ve kontrolü her zaman sizdedir:
- Fotoğraflar dahil tüm kasanızı doğrudan **Stüdyo** veya **Ayarlar** bölümünden **AES-256-GCM + PBKDF2-HMAC-SHA256** şifreli ZIP arşivi ya da düz JSON/ZIP olarak dışa aktarın ve geri yükleyin.
- Geçici küçük resimleri ve dışa aktarılan PDF/etiket önbellek dosyalarını tek dokunuşla temizleyin.
- Yerel cihaz kasanızı koruyarak bulut hesabınızı ve eşitlenmiş bulut verilerinizi **Ayarlar -> Hesap -> Hesabı Sil** üzerinden veya [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#crate-pin) aracılığıyla istediğiniz zaman kalıcı olarak silin.
- Yayıncının resmi politikasını inceleyin: [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#crate-pin).

## 6. Elektrik Güvenliği Uyarısı
KutuPin sigorta haritaları ve elektrik pano belgeleri yalnızca kişisel başvuru kayıtları olarak sunulur. Her zaman yerel elektrik yönetmeliklerine uyun, panolara müdahale etmeden önce ana gücü kesin ve herhangi bir kabloya veya bileşene dokunmadan önce onaylı bir voltaj test cihazıyla sıfır voltajı doğrulayın.
