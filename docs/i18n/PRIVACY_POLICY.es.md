# CajaPin — Política de Privacidad

**Última actualización:** 2026-12-03 · **ID de paquete:** `io.appfactory.cratepin`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | **Español** | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Almacenamiento Offline-First
Todas las habitaciones, cajas de almacenamiento, fotos, valoraciones de artículos y paneles de disyuntores se guardan **100 % localmente en tu dispositivo** en Room SQLite y en el almacenamiento interno de la app. Los fotogramas de cámara, escaneos de etiquetas QR y OCR de placas nunca salen de tu teléfono.

## 2. Cero Anuncios y Cero Rastreadores
CajaPin no contiene **ningún SDK publicitario**, **ninguna analítica de comportamiento** ni **bibliotecas de seguimiento de terceros**.

## 3. Modo Sin Conexión de Código Abierto (Edición `foss`)
La compilación de código abierto `foss` (distribuida en F-Droid, IzzyOnDroid y GitHub Releases) elimina por completo los permisos `INTERNET` y `ACCESS_NETWORK_STATE` y utiliza Tesseract 5 + ZXing de código abierto. Todo el inventario, fotos, mapas eléctricos y copias ZIP cifradas con AES-256-GCM permanecen exclusivamente en tu dispositivo.

## 4. Sincronización en la Nube Opcional (Edición `play`)
El inicio de sesión es estrictamente opcional. Si decides activarlo en la edición de Google Play mediante Google o correo y contraseña, solo los metadatos de la bóveda (nombres de habitaciones, etiquetas de cajas, resúmenes de artículos, listados de disyuntores y recuentos — nunca fotos ni credenciales de pago) se sincronizan con la base de datos de inquilino aislado de CajaPin (`crate-pin` en Firestore) vinculada a tu ID de usuario autenticado.

## 5. Copias Cifradas y Control de Datos
Conservas la propiedad y el control total de tus datos en todo momento:
- Exporta y restaura toda tu bóveda (incluidas las fotos) como archivo ZIP cifrado con **AES-256-GCM + PBKDF2-HMAC-SHA256** o JSON/ZIP sin cifrar desde **Estudio** o **Ajustes**.
- Borra miniaturas temporales y archivos PDF/etiquetas en caché con un toque.
- Elimina permanentemente tu cuenta en la nube y tus datos sincronizados en cualquier momento desde **Ajustes -> Cuenta -> Eliminar cuenta**, manteniendo intacta tu bóveda local, o mediante el [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#crate-pin).
- Consulta la política oficial del editor: [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#crate-pin).

## 6. Aviso de Seguridad Eléctrica
Los mapas de disyuntores y la documentación de cuadros eléctricos de CajaPin son solo registros de referencia personal. Respeta siempre la normativa eléctrica local, corta la corriente principal antes de intervenir un cuadro y verifica tensión cero con un comprobador homologado antes de tocar cualquier cable o componente.
