// Copyright © 2026 Djamel Labidine. All rights reserved.

import Foundation

struct LocalizedCopy {
    let create: String
    let library: String
    let scan: String
    let settings: String
    let stepType: String
    let stepContent: String
    let stepDesign: String
    let saveDesign: String
    let continueLabel: String
    let backLabel: String
    let aboutTitle: String
    let createdBy: String
    let copyNotice: String
    let scanPrompt: String
    let appearance: String
    let language: String
    let clearAll: String
    let moduleTitle: String
    let moduleDesc: String
    let eyeTitle: String
    let eyeDesc: String
    let gradTitle: String
    let gradDesc: String
    let frameTitle: String
    let frameDesc: String
    let frameExamples: String
    let frameQrSize: String
    let externalLogo: String
    let choosePhoto: String
    let removeLogo: String
    let chooseTitle: String
    let chooseSub: String
    let contentSub: String

    static func forLanguage(_ lang: AppLanguage) -> LocalizedCopy {
        switch lang {
        case .en:
            return .init(
                create: "Create", library: "Library", scan: "Scan", settings: "Settings",
                stepType: "Type", stepContent: "Content", stepDesign: "Design",
                saveDesign: "Save Design", continueLabel: "Continue", backLabel: "Back",
                aboutTitle: "About JoQR", createdBy: "Created by Djamel Labidine",
                copyNotice: "Copyright © 2026 Djamel Labidine. All rights reserved.",
                scanPrompt: "Point your camera at a QR code", appearance: "Appearance", language: "Language",
                clearAll: "Clear all", moduleTitle: "Module shape",
                moduleDesc: "Data modules are the tiny patterns inside your QR code that store your content. Pick a shape while keeping strong contrast.",
                eyeTitle: "Finder eyes",
                eyeDesc: "Finder eyes are the three corner markers scanners detect first to align and read the code.",
                gradTitle: "Color gradient",
                gradDesc: "Blend module colors seamlessly with linear, radial, or sweep gradients while keeping high contrast.",
                frameTitle: "Frames & CTA badges",
                frameDesc: "Frames wrap your centered QR code with a clear call to action so people know what to expect.",
                frameExamples: "Frame examples", frameQrSize: "QR size in frame",
                externalLogo: "External logo image", choosePhoto: "Choose Photo", removeLogo: "Remove",
                chooseTitle: "What do you want to encode?", chooseSub: "Pick a format below to start creating your QR code",
                contentSub: "Fill in your details below — everything stays private on your device"
            )
        case .ar:
            return .init(
                create: "إنشاء", library: "المكتبة", scan: "مسح", settings: "الإعدادات",
                stepType: "النوع", stepContent: "المحتوى", stepDesign: "التصميم",
                saveDesign: "حفظ التصميم", continueLabel: "متابعة", backLabel: "رجوع",
                aboutTitle: "حول JoQR", createdBy: "تطوير جمال لابدين (Djamel Labidine)",
                copyNotice: "جميع الحقوق محفوظة © 2026 جمال لابدين (Djamel Labidine).",
                scanPrompt: "وجّه الكاميرا نحو رمز QR", appearance: "المظهر", language: "اللغة",
                clearAll: "حذف الكل", moduleTitle: "شكل الوحدات",
                moduleDesc: "الوحدات هي النقاط الصغيرة داخل رمز QR التي تخزّن الرابط أو النص. اختر الشكل مع الحفاظ على التباين.",
                eyeTitle: "عيون التحديد",
                eyeDesc: "عيون التحديد هي المربعات الثلاثة في الزوايا التي يلتقطها الماسح أولاً لتوجيه الرمز وقراءته.",
                gradTitle: "التدرج اللوني",
                gradDesc: "امزج ألوان الوحدات بتدرج خطي أو دائري أو طيفي مع الحفاظ على تباين المسح.",
                frameTitle: "الإطارات وشارات المسح",
                frameDesc: "تُحيط الإطارات برمز QR المتوسّط برسالة واضحة تشجّع المستخدمين على المسح الفوري.",
                frameExamples: "أمثلة إطارات جاهزة", frameQrSize: "حجم رمز QR داخل الإطار",
                externalLogo: "شعار خارجي من الصور", choosePhoto: "اختيار صورة", removeLogo: "إزالة",
                chooseTitle: "ماذا تريد أن ترمّز؟", chooseSub: "اختر نوع المحتوى للبدء في تصميم رمز QR الخاص بك",
                contentSub: "أدخل التفاصيل أدناه — تبقى بياناتك خاصة بالكامل على هاتفك"
            )
        case .es:
            return .init(
                create: "Crear", library: "Biblioteca", scan: "Escanear", settings: "Ajustes",
                stepType: "Tipo", stepContent: "Contenido", stepDesign: "Diseño",
                saveDesign: "Guardar diseño", continueLabel: "Continuar", backLabel: "Atrás",
                aboutTitle: "Acerca de JoQR", createdBy: "Creado por Djamel Labidine",
                copyNotice: "Copyright © 2026 Djamel Labidine. Todos los derechos reservados.",
                scanPrompt: "Apunta la cámara a un código QR", appearance: "Apariencia", language: "Idioma",
                clearAll: "Borrar todo", moduleTitle: "Forma de módulos",
                moduleDesc: "Los módulos almacenan tu contenido. Elige una forma manteniendo un alto contraste.",
                eyeTitle: "Ojos buscadores",
                eyeDesc: "Son los tres marcadores de esquina que el escáner detecta primero para alinear el código.",
                gradTitle: "Degradado de color",
                gradDesc: "Combina los colores con degradados lineales, radiales o cónicos manteniendo el contraste.",
                frameTitle: "Marcos y avisos CTA",
                frameDesc: "Los marcos rodean tu QR centrado con un mensaje claro para invitar al escaneo.",
                frameExamples: "Ejemplos de marcos", frameQrSize: "Tamaño del QR en marco",
                externalLogo: "Logo externo de Fotos", choosePhoto: "Elegir foto", removeLogo: "Quitar",
                chooseTitle: "¿Qué deseas codificar?", chooseSub: "Elige un formato QR para comenzar",
                contentSub: "Completa los datos abajo — todo permanece privado en tu dispositivo"
            )
        case .fr:
            return .init(
                create: "Créer", library: "Bibliothèque", scan: "Scanner", settings: "Réglages",
                stepType: "Type", stepContent: "Contenu", stepDesign: "Design",
                saveDesign: "Enregistrer", continueLabel: "Continuer", backLabel: "Retour",
                aboutTitle: "À propos de JoQR", createdBy: "Créé par Djamel Labidine",
                copyNotice: "Copyright © 2026 Djamel Labidine. Tous droits réservés.",
                scanPrompt: "Pointez la caméra vers un QR code", appearance: "Apparence", language: "Langue",
                clearAll: "Tout supprimer", moduleTitle: "Forme des modules",
                moduleDesc: "Les modules stockent vos données. Choisissez une géométrie avec un bon contraste.",
                eyeTitle: "Yeux de repérage",
                eyeDesc: "Les trois repères d'angle détectés en premier pour aligner et lire le QR code.",
                gradTitle: "Dégradé de couleur",
                gradDesc: "Fusionnez les couleurs en dégradé linéaire, radial ou conique tout en gardant un bon contraste.",
                frameTitle: "Cadres & badges",
                frameDesc: "Les cadres entourent votre QR centré avec une invite claire au scan.",
                frameExamples: "Exemples de cadres", frameQrSize: "Taille du QR dans le cadre",
                externalLogo: "Logo externe (Photos)", choosePhoto: "Choisir photo", removeLogo: "Retirer",
                chooseTitle: "Que souhaitez-vous encoder ?", chooseSub: "Choisissez un format QR pour commencer",
                contentSub: "Renseignez les champs ci-dessous — tout reste privé sur votre appareil"
            )
        case .de:
            return .init(
                create: "Erstellen", library: "Bibliothek", scan: "Scannen", settings: "Einstellungen",
                stepType: "Typ", stepContent: "Inhalt", stepDesign: "Design",
                saveDesign: "Speichern", continueLabel: "Weiter", backLabel: "Zurück",
                aboutTitle: "Über JoQR", createdBy: "Erstellt von Djamel Labidine",
                copyNotice: "Copyright © 2026 Djamel Labidine. Alle Rechte vorbehalten.",
                scanPrompt: "Kamera auf einen QR-Code richten", appearance: "Erscheinungsbild", language: "Sprache",
                clearAll: "Alle löschen", moduleTitle: "Modulform",
                moduleDesc: "Module speichern Ihre Daten. Wählen Sie eine Form mit starkem Kontrast.",
                eyeTitle: "Suchmuster-Augen",
                eyeDesc: "Die drei Eckmarkierungen richten den QR-Code beim Scannen blitzschnell aus.",
                gradTitle: "Farbverlauf",
                gradDesc: "Mischen Sie Modulfarben linear, radial oder als Sweep-Verlauf bei klarem Kontrast.",
                frameTitle: "Rahmen & Badges",
                frameDesc: "Rahmen umschließen Ihren zentrierten QR-Code mit einer klaren Scan-Aufforderung.",
                frameExamples: "Rahmen-Beispiele", frameQrSize: "QR-Größe im Rahmen",
                externalLogo: "Externes Logo (Fotos)", choosePhoto: "Foto wählen", removeLogo: "Entfernen",
                chooseTitle: "Was möchten Sie kodieren?", chooseSub: "Wählen Sie ein QR-Format für den Start",
                contentSub: "Details unten eingeben — alles bleibt privat auf Ihrem Gerät"
            )
        }
    }
}
