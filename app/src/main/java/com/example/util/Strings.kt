package com.example.util

enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val shortBadge: String,
    val localeTag: String
) {
    EN("en", "English", "English", "EN", "en"),
    BN("bn", "বাংলা", "Bengali", "বাং", "bn"),
    HI("hi", "हिन्दी", "Hindi", "HI", "hi"),
    DE("de", "Deutsch", "German", "DE", "de"),
    FR("fr", "Français", "French", "FR", "fr"),
    IT("it", "Italiano", "Italian", "IT", "it"),
    ES("es", "Español", "Spanish", "ES", "es"),
    AR("ar", "العربية", "Arabic", "AR", "ar");

    companion object {
        fun fromCodeOrName(raw: String?): AppLanguage {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return EN
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) ||
                    it.code.equals(trimmed, ignoreCase = true)
            } ?: EN
        }
    }
}

object Strings {

    fun pick(
        lang: AppLanguage,
        en: String,
        bn: String,
        hi: String = en,
        de: String = en,
        fr: String = en,
        it: String = en,
        es: String = en,
        ar: String = en
    ): String = when (lang) {
        AppLanguage.EN -> en
        AppLanguage.BN -> bn
        AppLanguage.HI -> hi
        AppLanguage.DE -> de
        AppLanguage.FR -> fr
        AppLanguage.IT -> it
        AppLanguage.ES -> es
        AppLanguage.AR -> ar
    }

    fun appName(lang: AppLanguage) = pick(
        lang,
        en = "My Finance",
        bn = "মাই ফাইন্যান্স",
        hi = "माई फाइनेंस",
        de = "My Finance",
        fr = "My Finance",
        it = "My Finance",
        es = "My Finance",
        ar = "مالي الشخصي"
    )

    fun dashboard(lang: AppLanguage) = pick(
        lang,
        en = "Dashboard",
        bn = "ড্যাশবোর্ড",
        hi = "डैशबोर्ड",
        de = "Übersicht",
        fr = "Tableau de bord",
        it = "Dashboard",
        es = "Panel",
        ar = "لوحة التحكم"
    )

    fun transactions(lang: AppLanguage) = pick(
        lang,
        en = "Transactions",
        bn = "লেনদেন",
        hi = "लेनदेन",
        de = "Transaktionen",
        fr = "Transactions",
        it = "Transazioni",
        es = "Transacciones",
        ar = "المعاملات"
    )

    fun accounts(lang: AppLanguage) = pick(
        lang,
        en = "Accounts",
        bn = "অ্যাকাউন্ট",
        hi = "खाते",
        de = "Konten",
        fr = "Comptes",
        it = "Conti",
        es = "Cuentas",
        ar = "الحسابات"
    )

    fun loansAndDebts(lang: AppLanguage) = pick(
        lang,
        en = "Loans & Debts",
        bn = "ধার ও ঋণ",
        hi = "ऋण और उधार",
        de = "Kredite & Schulden",
        fr = "Prêts et dettes",
        it = "Prestiti e debiti",
        es = "Préstamos y deudas",
        ar = "القروض والديون"
    )

    fun budgetsAndGoals(lang: AppLanguage) = pick(
        lang,
        en = "Budgets & Goals",
        bn = "বাজেট ও লক্ষ্য",
        hi = "बजट और लक्ष्य",
        de = "Budgets & Ziele",
        fr = "Budgets et objectifs",
        it = "Budget e obiettivi",
        es = "Presupuestos y metas",
        ar = "الميزانيات والأهداف"
    )

    fun reports(lang: AppLanguage) = pick(
        lang,
        en = "Reports",
        bn = "রিপোর্ট",
        hi = "रिपोर्ट",
        de = "Berichte",
        fr = "Rapports",
        it = "Report",
        es = "Informes",
        ar = "التقارير"
    )

    fun totalBalance(lang: AppLanguage) = pick(
        lang,
        en = "Total Balance",
        bn = "মোট স্থিতি",
        hi = "कुल शेष",
        de = "Gesamtsaldo",
        fr = "Solde total",
        it = "Saldo totale",
        es = "Saldo total",
        ar = "إجمالي الرصيد"
    )

    fun thisMonth(lang: AppLanguage) = pick(
        lang,
        en = "This Month",
        bn = "এই মাস",
        hi = "इस महीने",
        de = "Dieser Monat",
        fr = "Ce mois-ci",
        it = "Questo mese",
        es = "Este mes",
        ar = "هذا الشهر"
    )

    fun totalIncome(lang: AppLanguage) = pick(
        lang,
        en = "Total Income",
        bn = "মোট আয়",
        hi = "कुल आय",
        de = "Gesamteinnahmen",
        fr = "Revenus totaux",
        it = "Entrate totali",
        es = "Ingresos totales",
        ar = "إجمالي الدخل"
    )

    fun totalExpense(lang: AppLanguage) = pick(
        lang,
        en = "Total Expense",
        bn = "মোট ব্যয়",
        hi = "कुल खर्च",
        de = "Gesamtausgaben",
        fr = "Dépenses totales",
        it = "Spese totali",
        es = "Gastos totales",
        ar = "إجمالي المصروفات"
    )

    fun netSavings(lang: AppLanguage) = pick(
        lang,
        en = "Net Savings",
        bn = "নিট সঞ্চয়",
        hi = "शुद्ध बचत",
        de = "Nettoersparnis",
        fr = "Épargne nette",
        it = "Risparmio netto",
        es = "Ahorro neto",
        ar = "صافي المدخرات"
    )

    fun addIncome(lang: AppLanguage) = pick(
        lang,
        en = "Add Income",
        bn = "আয় যোগ",
        hi = "आय जोड़ें",
        de = "Einnahme",
        fr = "Revenu",
        it = "Entrata",
        es = "Ingreso",
        ar = "إضافة دخل"
    )

    fun addExpense(lang: AppLanguage) = pick(
        lang,
        en = "Add Expense",
        bn = "ব্যয় যোগ",
        hi = "खर्च जोड़ें",
        de = "Ausgabe",
        fr = "Dépense",
        it = "Spesa",
        es = "Gasto",
        ar = "إضافة مصروف"
    )

    fun transfer(lang: AppLanguage) = pick(
        lang,
        en = "Transfer",
        bn = "ট্রান্সফার",
        hi = "ट्रांसफर",
        de = "Umbuchung",
        fr = "Virement",
        it = "Trasferimento",
        es = "Transferencia",
        ar = "تحويل"
    )

    fun addLoan(lang: AppLanguage) = pick(
        lang,
        en = "Add Loan",
        bn = "ধার যোগ",
        hi = "ऋण जोड़ें",
        de = "Kredit",
        fr = "Prêt",
        it = "Prestito",
        es = "Préstamo",
        ar = "إضافة قرض"
    )

    fun recentTransactions(lang: AppLanguage) = pick(
        lang,
        en = "Recent Transactions",
        bn = "সাম্প্রতিক লেনদেন",
        hi = "हाल के लेनदेन",
        de = "Letzte Transaktionen",
        fr = "Transactions récentes",
        it = "Transazioni recenti",
        es = "Transacciones recientes",
        ar = "أحدث المعاملات"
    )

    fun viewAll(lang: AppLanguage) = pick(
        lang,
        en = "View All",
        bn = "সব দেখুন",
        hi = "सभी देखें",
        de = "Alle ansehen",
        fr = "Tout voir",
        it = "Vedi tutto",
        es = "Ver todo",
        ar = "عرض الكل"
    )

    fun noTransactions(lang: AppLanguage) = pick(
        lang,
        en = "No transactions found",
        bn = "কোনো লেনদেন পাওয়া যায়নি",
        hi = "कोई लेनदेन नहीं मिला",
        de = "Keine Transaktionen gefunden",
        fr = "Aucune transaction trouvée",
        it = "Nessuna transazione trovata",
        es = "No se encontraron transacciones",
        ar = "لا توجد معاملات"
    )

    fun all(lang: AppLanguage) = pick(
        lang,
        en = "All",
        bn = "সকল",
        hi = "सभी",
        de = "Alle",
        fr = "Tout",
        it = "Tutti",
        es = "Todos",
        ar = "الكل"
    )

    fun income(lang: AppLanguage) = pick(
        lang,
        en = "Income",
        bn = "আয়",
        hi = "आय",
        de = "Einnahmen",
        fr = "Revenus",
        it = "Entrate",
        es = "Ingresos",
        ar = "الدخل"
    )

    fun expense(lang: AppLanguage) = pick(
        lang,
        en = "Expense",
        bn = "ব্যয়",
        hi = "खर्च",
        de = "Ausgaben",
        fr = "Dépenses",
        it = "Spese",
        es = "Gastos",
        ar = "المصروف"
    )

    fun searchPlaceholder(lang: AppLanguage) = pick(
        lang,
        en = "Search by note or description...",
        bn = "নোট বা বিবরণ অনুসন্ধান করুন...",
        hi = "नोट या विवरण से खोजें...",
        de = "Nach Notiz oder Beschreibung suchen...",
        fr = "Rechercher par note ou description...",
        it = "Cerca per nota o descrizione...",
        es = "Buscar por nota o descripción...",
        ar = "ابحث بالملاحظة أو الوصف..."
    )

    fun lentMoney(lang: AppLanguage) = pick(
        lang,
        en = "Money Lent (Receivable)",
        bn = "পাওনা (ধার দেওয়া)",
        hi = "उधार दिया (प्राप्य)",
        de = "Verliehen (Forderung)",
        fr = "Prêté (À recevoir)",
        it = "Prestato (Credito)",
        es = "Prestado (Por cobrar)",
        ar = "مقرض (مستحق)"
    )

    fun borrowedMoney(lang: AppLanguage) = pick(
        lang,
        en = "Money Borrowed (Payable)",
        bn = "দেনা (ঋণ নেওয়া)",
        hi = "उधार लिया (देय)",
        de = "Geliehen (Verbindlichkeit)",
        fr = "Emprunté (À payer)",
        it = "Preso in prestito (Debito)",
        es = "Prestado recibido (Por pagar)",
        ar = "مقترض (واجب السداد)"
    )

    fun principal(lang: AppLanguage) = pick(
        lang,
        en = "Principal",
        bn = "মূল টাকা",
        hi = "मूलधन",
        de = "Hauptbetrag",
        fr = "Capital",
        it = "Capitale",
        es = "Principal",
        ar = "أصل المبلغ"
    )

    fun paid(lang: AppLanguage) = pick(
        lang,
        en = "Paid",
        bn = "পরিশোধ",
        hi = "चुकाया",
        de = "Bezahlt",
        fr = "Payé",
        it = "Pagato",
        es = "Pagado",
        ar = "المدفوع"
    )

    fun remaining(lang: AppLanguage) = pick(
        lang,
        en = "Remaining",
        bn = "বাকি",
        hi = "शेष",
        de = "Verbleibend",
        fr = "Restant",
        it = "Residuo",
        es = "Restante",
        ar = "المتبقي"
    )

    fun collectPayment(lang: AppLanguage) = pick(
        lang,
        en = "Collect",
        bn = "টাকা গ্রহণ",
        hi = "वसूल करें",
        de = "Einziehen",
        fr = "Encaisser",
        it = "Incassa",
        es = "Cobrar",
        ar = "تحصيل"
    )

    fun repay(lang: AppLanguage) = pick(
        lang,
        en = "Repay",
        bn = "পরিশোধ করুন",
        hi = "चुकाएं",
        de = "Zurückzahlen",
        fr = "Rembourser",
        it = "Rimborsa",
        es = "Reembolsar",
        ar = "سداد"
    )

    fun settled(lang: AppLanguage) = pick(
        lang,
        en = "Settled",
        bn = "পরিশোধিত",
        hi = "निपटान",
        de = "Beglichen",
        fr = "Réglé",
        it = "Saldato",
        es = "Liquidado",
        ar = "مسوى"
    )

    fun active(lang: AppLanguage) = pick(
        lang,
        en = "Active",
        bn = "চলমান",
        hi = "सक्रिय",
        de = "Aktiv",
        fr = "Actif",
        it = "Attivo",
        es = "Activo",
        ar = "نشط"
    )

    fun budgets(lang: AppLanguage) = pick(
        lang,
        en = "Monthly Budgets",
        bn = "মাসিক বাজেট",
        hi = "मासिक बजट",
        de = "Monatsbudgets",
        fr = "Budgets mensuels",
        it = "Budget mensili",
        es = "Presupuestos mensuales",
        ar = "الميزانيات الشهرية"
    )

    fun savingsGoals(lang: AppLanguage) = pick(
        lang,
        en = "Savings Goals",
        bn = "সঞ্চয় লক্ষ্য",
        hi = "बचत लक्ष्य",
        de = "Sparziele",
        fr = "Objectifs d'épargne",
        it = "Obiettivi di risparmio",
        es = "Metas de ahorro",
        ar = "أهداف الادخار"
    )

    fun setBudget(lang: AppLanguage) = pick(
        lang,
        en = "Set Budget",
        bn = "বাজেট নির্ধারণ",
        hi = "बजट सेट करें",
        de = "Budget festlegen",
        fr = "Définir le budget",
        it = "Imposta budget",
        es = "Definir presupuesto",
        ar = "تعيين الميزانية"
    )

    fun addGoal(lang: AppLanguage) = pick(
        lang,
        en = "Add Goal",
        bn = "নতুন লক্ষ্য যোগ",
        hi = "लक्ष्य जोड़ें",
        de = "Ziel hinzufügen",
        fr = "Ajouter un objectif",
        it = "Aggiungi obiettivo",
        es = "Añadir meta",
        ar = "إضافة هدف"
    )

    fun exportCsv(lang: AppLanguage) = pick(
        lang,
        en = "Export CSV",
        bn = "CSV এক্সপোর্ট করুন",
        hi = "CSV निर्यात करें",
        de = "CSV exportieren",
        fr = "Exporter CSV",
        it = "Esporta CSV",
        es = "Exportar CSV",
        ar = "تصدير CSV"
    )

    fun categoryBreakdown(lang: AppLanguage) = pick(
        lang,
        en = "Category Breakdown",
        bn = "ক্যাটাগরি ভিত্তিক ব্যয়",
        hi = "श्रेणीवार विवरण",
        de = "Kategorien",
        fr = "Répartition par catégorie",
        it = "Ripartizione per categoria",
        es = "Desglose por categoría",
        ar = "توزيع الفئات"
    )

    fun selectAccount(lang: AppLanguage) = pick(
        lang,
        en = "Select Account",
        bn = "অ্যাকাউন্ট নির্বাচন করুন",
        hi = "खाता चुनें",
        de = "Konto auswählen",
        fr = "Sélectionner un compte",
        it = "Seleziona conto",
        es = "Seleccionar cuenta",
        ar = "اختر الحساب"
    )

    fun selectCategory(lang: AppLanguage) = pick(
        lang,
        en = "Select Category",
        bn = "ক্যাটাগরি নির্বাচন করুন",
        hi = "श्रेणी चुनें",
        de = "Kategorie auswählen",
        fr = "Sélectionner une catégorie",
        it = "Seleziona categoria",
        es = "Seleccionar categoría",
        ar = "اختر الفئة"
    )

    fun fromAccount(lang: AppLanguage) = pick(
        lang,
        en = "From Account",
        bn = "উৎস অ্যাকাউন্ট",
        hi = "स्रोत खाता",
        de = "Von Konto",
        fr = "Compte source",
        it = "Dal conto",
        es = "Cuenta origen",
        ar = "من الحساب"
    )

    fun toAccount(lang: AppLanguage) = pick(
        lang,
        en = "To Account",
        bn = "গন্তব্য অ্যাকাউন্ট",
        hi = "गंतव्य खाता",
        de = "Auf Konto",
        fr = "Compte destinataire",
        it = "Al conto",
        es = "Cuenta destino",
        ar = "إلى الحساب"
    )

    fun amount(lang: AppLanguage) = pick(
        lang,
        en = "Amount",
        bn = "টাকার পরিমাণ",
        hi = "राशि",
        de = "Betrag",
        fr = "Montant",
        it = "Importo",
        es = "Monto",
        ar = "المبلغ"
    )

    fun date(lang: AppLanguage) = pick(
        lang,
        en = "Date",
        bn = "তারিখ",
        hi = "तारीख",
        de = "Datum",
        fr = "Date",
        it = "Data",
        es = "Fecha",
        ar = "التاريخ"
    )

    fun note(lang: AppLanguage) = pick(
        lang,
        en = "Note (Optional)",
        bn = "নোট (ঐচ্ছিক)",
        hi = "नोट (वैकल्पिक)",
        de = "Notiz (Optional)",
        fr = "Note (Optionnel)",
        it = "Nota (Opzionale)",
        es = "Nota (Opcional)",
        ar = "ملاحظة (اختياري)"
    )

    fun personName(lang: AppLanguage) = pick(
        lang,
        en = "Person Name",
        bn = "ব্যক্তির নাম",
        hi = "व्यक्ति का नाम",
        de = "Name der Person",
        fr = "Nom de la personne",
        it = "Nome persona",
        es = "Nombre de la persona",
        ar = "اسم الشخص"
    )

    fun phone(lang: AppLanguage) = pick(
        lang,
        en = "Phone (Optional)",
        bn = "ফোন নম্বর (ঐচ্ছিক)",
        hi = "फ़ोन नंबर (वैकल्पिक)",
        de = "Telefon (Optional)",
        fr = "Téléphone (Optionnel)",
        it = "Telefono (Opzionale)",
        es = "Teléfono (Opcional)",
        ar = "الهاتف (اختياري)"
    )

    fun save(lang: AppLanguage) = pick(
        lang,
        en = "Save",
        bn = "সংরক্ষণ করুন",
        hi = "सहेजें",
        de = "Speichern",
        fr = "Enregistrer",
        it = "Salva",
        es = "Guardar",
        ar = "حفظ"
    )

    fun cancel(lang: AppLanguage) = pick(
        lang,
        en = "Cancel",
        bn = "বাতিল",
        hi = "रद्द करें",
        de = "Abbrechen",
        fr = "Annuler",
        it = "Annulla",
        es = "Cancelar",
        ar = "إلغاء"
    )

    fun delete(lang: AppLanguage) = pick(
        lang,
        en = "Delete",
        bn = "মুছে ফেলুন",
        hi = "हटाएं",
        de = "Löschen",
        fr = "Supprimer",
        it = "Elimina",
        es = "Eliminar",
        ar = "حذف"
    )

    fun edit(lang: AppLanguage) = pick(
        lang,
        en = "Edit",
        bn = "সম্পাদনা",
        hi = "संपादित करें",
        de = "Bearbeiten",
        fr = "Modifier",
        it = "Modifica",
        es = "Editar",
        ar = "تعديل"
    )

    fun addAccount(lang: AppLanguage) = pick(
        lang,
        en = "Add Account",
        bn = "নতুন অ্যাকাউন্ট যোগ",
        hi = "खाता जोड़ें",
        de = "Konto hinzufügen",
        fr = "Ajouter un compte",
        it = "Aggiungi conto",
        es = "Añadir cuenta",
        ar = "إضافة حساب"
    )

    fun openingBalance(lang: AppLanguage) = pick(
        lang,
        en = "Opening Balance",
        bn = "প্রারম্ভিক স্থিতি",
        hi = "प्रारंभिक शेष",
        de = "Anfangssaldo",
        fr = "Solde d'ouverture",
        it = "Saldo iniziale",
        es = "Saldo inicial",
        ar = "الرصيد الافتتاحي"
    )

    fun accountName(lang: AppLanguage) = pick(
        lang,
        en = "Account Name",
        bn = "অ্যাকাউন্টের নাম",
        hi = "खाते का नाम",
        de = "Kontoname",
        fr = "Nom du compte",
        it = "Nome conto",
        es = "Nombre de cuenta",
        ar = "اسم الحساب"
    )

    fun accountType(lang: AppLanguage) = pick(
        lang,
        en = "Account Type",
        bn = "অ্যাকাউন্টের ধরন",
        hi = "खाते का प्रकार",
        de = "Kontotyp",
        fr = "Type de compte",
        it = "Tipo di conto",
        es = "Tipo de cuenta",
        ar = "نوع الحساب"
    )

    fun deposit(lang: AppLanguage) = pick(
        lang,
        en = "Deposit",
        bn = "জমা করুন",
        hi = "जमा करें",
        de = "Einzahlen",
        fr = "Déposer",
        it = "Deposita",
        es = "Depositar",
        ar = "إيداع"
    )

    fun withdraw(lang: AppLanguage) = pick(
        lang,
        en = "Withdraw",
        bn = "উত্তোলন করুন",
        hi = "निकासी करें",
        de = "Abheben",
        fr = "Retirer",
        it = "Preleva",
        es = "Retirar",
        ar = "سحب"
    )

    fun overBudget(lang: AppLanguage) = pick(
        lang,
        en = "Over Budget!",
        bn = "বাজেট অতিক্রান্ত!",
        hi = "बजट से अधिक!",
        de = "Budget überschritten!",
        fr = "Budget dépassé !",
        it = "Oltre il budget!",
        es = "¡Presupuesto excedido!",
        ar = "تجاوز الميزانية!"
    )

    fun targetAmount(lang: AppLanguage) = pick(
        lang,
        en = "Target Amount",
        bn = "লক্ষ্যের পরিমাণ",
        hi = "लक्ष्य राशि",
        de = "Zielbetrag",
        fr = "Montant cible",
        it = "Importo obiettivo",
        es = "Monto objetivo",
        ar = "المبلغ المستهدف"
    )

    fun savedAmount(lang: AppLanguage) = pick(
        lang,
        en = "Saved Amount",
        bn = "সঞ্চিত পরিমাণ",
        hi = "बचत राशि",
        de = "Gesparter Betrag",
        fr = "Montant épargné",
        it = "Importo risparmiato",
        es = "Monto ahorrado",
        ar = "المبلغ المدخر"
    )

    fun completed(lang: AppLanguage) = pick(
        lang,
        en = "Completed!",
        bn = "সম্পূর্ণ হয়েছে!",
        hi = "पूर्ण हुआ!",
        de = "Abgeschlossen!",
        fr = "Terminé !",
        it = "Completato!",
        es = "¡Completado!",
        ar = "مكتمل!"
    )

    fun language(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ভাষা: বাংলা"
        AppLanguage.EN -> "Language: English"
        AppLanguage.HI -> "भाषा: हिन्दी"
        AppLanguage.DE -> "Sprache: Deutsch"
        AppLanguage.FR -> "Langue : Français"
        AppLanguage.IT -> "Lingua: Italiano"
        AppLanguage.ES -> "Idioma: Español"
        AppLanguage.AR -> "اللغة: العربية"
    }

    fun switchLanguage(lang: AppLanguage) = pick(
        lang,
        en = "Change Language",
        bn = "ভাষা পরিবর্তন",
        hi = "भाषा बदलें",
        de = "Sprache ändern",
        fr = "Changer de langue",
        it = "Cambia lingua",
        es = "Cambiar idioma",
        ar = "تغيير اللغة"
    )

    fun monthlyOverview(lang: AppLanguage) = pick(
        lang,
        en = "Monthly Overview",
        bn = "মাসিক পরিসংখ্যান",
        hi = "मासिक विवरण",
        de = "Monatsübersicht",
        fr = "Aperçu mensuel",
        it = "Riepilogo mensile",
        es = "Resumen mensual",
        ar = "ملخص الشهر"
    )

    fun availableBalance(lang: AppLanguage) = pick(
        lang,
        en = "Available Balance",
        bn = "উপলব্ধ ব্যালেন্স",
        hi = "उपलब्ध शेष",
        de = "Verfügbares Guthaben",
        fr = "Solde disponible",
        it = "Saldo disponibile",
        es = "Saldo disponible",
        ar = "الرصيد المتاح"
    )

    fun insufficientBalanceWarning(accountName: String, available: String, requested: String, lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "অপর্যাপ্ত ব্যালেন্স! $accountName-এ উপলব্ধ আছে মাত্র $available, কিন্তু আপনি $requested খরচ বা ট্রান্সফার করার চেষ্টা করেছেন।"
        AppLanguage.HI -> "अपर्याप्त शेष! $accountName में केवल $available उपलब्ध हैं, आपने $requested का अनुरोध किया।"
        AppLanguage.DE -> "Unzureichendes Guthaben! In $accountName sind nur $available verfügbar ($requested angefordert)."
        AppLanguage.FR -> "Solde insuffisant ! $accountName ne dispose que de $available ($requested demandé)."
        AppLanguage.IT -> "Saldo insufficiente! $accountName ha solo $available disponibili (richiesti $requested)."
        AppLanguage.ES -> "¡Saldo insuficiente! $accountName solo tiene $available disponibles ($requested solicitados)."
        AppLanguage.AR -> "رصيد غير كافٍ! يتوفر $available فقط في $accountName."
        AppLanguage.EN -> "Insufficient balance! $accountName has only $available available, but you requested $requested."
    }

    fun transferExceedsBalanceWarning(lang: AppLanguage) = pick(
        lang,
        en = "Transfer amount cannot exceed source account available balance!",
        bn = "ট্রান্সফারের পরিমাণ উৎস অ্যাকাউন্টের ব্যালেন্সের চেয়ে বেশি হতে পারে না!",
        hi = "ट्रांसफर राशि स्रोत खाते के शेष से अधिक नहीं हो सकती!",
        de = "Überweisungsbetrag darf das Guthaben des Quellkontos nicht überschreiten!",
        fr = "Le montant du virement ne peut pas dépasser le solde du compte source !",
        it = "L'importo del trasferimento non può superare il saldo disponibile!",
        es = "¡El monto de transferencia no puede superar el saldo disponible!",
        ar = "لا يمكن أن يتجاوز مبلغ التحويل رصيد الحساب المصدر!"
    )

    fun netWorth(lang: AppLanguage) = pick(
        lang,
        en = "Net Worth (Assets - Liabilities)",
        bn = "নিট সম্পদ (সম্পদ - দায়)",
        hi = "शुद्ध संपत्ति",
        de = "Nettovermögen",
        fr = "Valeur nette",
        it = "Patrimonio netto",
        es = "Patrimonio neto",
        ar = "صافي الثروة"
    )

    fun totalLiabilities(lang: AppLanguage) = pick(
        lang,
        en = "Total Liabilities (Debts)",
        bn = "মোট দেনা (দায়)",
        hi = "कुल देनदारियां",
        de = "Gesamtverbindlichkeiten",
        fr = "Passif total",
        it = "Passività totali",
        es = "Pasivos totales",
        ar = "إجمالي الالتزامات"
    )

    fun totalReceivables(lang: AppLanguage) = pick(
        lang,
        en = "Total Receivables (Lent)",
        bn = "মোট পাওনা (প্রাপ্য)",
        hi = "कुल प्राप्य",
        de = "Gesamtforderungen",
        fr = "Créances totales",
        it = "Crediti totali",
        es = "Cuentas por cobrar",
        ar = "إجمالي المستحقات"
    )

    fun liquidAssets(lang: AppLanguage) = pick(
        lang,
        en = "Liquid Money (Cash & Bank)",
        bn = "তারল্য নগদ ও ব্যাংক",
        hi = "तरल नकदी और बैंक",
        de = "Liquide Mittel",
        fr = "Liquidités (Espèces & Banque)",
        it = "Liquidità (Contanti e Banca)",
        es = "Liquidez (Efectivo y Banco)",
        ar = "السيولة (نقد وبنك)"
    )

    fun loanHistory(lang: AppLanguage) = pick(
        lang,
        en = "Payment History",
        bn = "লেনদেনের ইতিহাস",
        hi = "भुगतान इतिहास",
        de = "Zahlungsverlauf",
        fr = "Historique des paiements",
        it = "Cronologia pagamenti",
        es = "Historial de pagos",
        ar = "سجل المدفوعات"
    )

    fun noPaymentHistory(lang: AppLanguage) = pick(
        lang,
        en = "No repayment or collection recorded yet",
        bn = "এখনো কোনো পরিশোধ বা আদায়ের ইতিহাস নেই",
        hi = "अभी तक कोई भुगतान दर्ज नहीं",
        de = "Noch keine Rückzahlungen erfasst",
        fr = "Aucun remboursement enregistré",
        it = "Nessun pagamento registrato",
        es = "Sin pagos registrados aún",
        ar = "لا يوجد سجل سداد بعد"
    )

    fun loanDetails(lang: AppLanguage) = pick(
        lang,
        en = "Loan Details",
        bn = "ধার/ঋণের বিবরণ",
        hi = "ऋण विवरण",
        de = "Kreditdetails",
        fr = "Détails du prêt",
        it = "Dettagli prestito",
        es = "Detalles del préstamo",
        ar = "تفاصيل القرض"
    )

    fun transactionDate(lang: AppLanguage) = pick(
        lang,
        en = "Transaction Date (DD/MM/YYYY)*",
        bn = "লেনদেনের তারিখ (দিন/মাস/বছর)*",
        hi = "लेनदेन की तारीख (DD/MM/YYYY)*",
        de = "Transaktionsdatum (TT/MM/JJJJ)*",
        fr = "Date de transaction (JJ/MM/AAAA)*",
        it = "Data transazione (GG/MM/AAAA)*",
        es = "Fecha de transacción (DD/MM/AAAA)*",
        ar = "تاريخ المعاملة (DD/MM/YYYY)*"
    )

    fun selectDate(lang: AppLanguage) = pick(
        lang,
        en = "Select Date",
        bn = "তারিখ নির্বাচন করুন",
        hi = "तारीख चुनें",
        de = "Datum wählen",
        fr = "Choisir la date",
        it = "Seleziona data",
        es = "Seleccionar fecha",
        ar = "اختر التاريخ"
    )

    fun invalidDateError(lang: AppLanguage) = pick(
        lang,
        en = "Transaction date is required. Please select or enter valid DD/MM/YYYY",
        bn = "লেনদেনের তারিখ আবশ্যক। সঠিক ফরম্যাট (DD/MM/YYYY) নির্বাচন করুন",
        hi = "सही तारीख (DD/MM/YYYY) दर्ज करें",
        de = "Gültiges Datum erforderlich (TT/MM/JJJJ)",
        fr = "Date valide requise (JJ/MM/AAAA)",
        it = "Data valida obbligatoria (GG/MM/AAAA)",
        es = "Fecha válida obligatoria (DD/MM/AAAA)",
        ar = "يرجى إدخال تاريخ صحيح (DD/MM/YYYY)"
    )

    fun openingBalanceDate(lang: AppLanguage) = pick(
        lang,
        en = "Opening Balance Date (DD/MM/YYYY)*",
        bn = "প্রারম্ভিক ব্যালেন্সের তারিখ (দিন/মাস/বছর)*",
        hi = "प्रारंभिक शेष तारीख (DD/MM/YYYY)*",
        de = "Anfangssaldo-Datum (TT/MM/JJJJ)*",
        fr = "Date du solde initial (JJ/MM/AAAA)*",
        it = "Data saldo iniziale (GG/MM/AAAA)*",
        es = "Fecha de saldo inicial (DD/MM/AAAA)*",
        ar = "تاريخ الرصيد الافتتاحي*"
    )

    fun accountStatement(lang: AppLanguage) = pick(
        lang,
        en = "Account Statement",
        bn = "অ্যাকাউন্ট স্টেটমেন্ট",
        hi = "खाता विवरण",
        de = "Kontoauszug",
        fr = "Relevé de compte",
        it = "Estratto conto",
        es = "Estado de cuenta",
        ar = "كشف حساب"
    )

    fun runningBalance(lang: AppLanguage) = pick(
        lang,
        en = "Running Balance",
        bn = "অবশিষ্ট ব্যালেন্স",
        hi = "चालू शेष",
        de = "Laufender Saldo",
        fr = "Solde courant",
        it = "Saldo progressivo",
        es = "Saldo acumulado",
        ar = "الرصيد الجاري"
    )

    fun filterThisMonth(lang: AppLanguage) = thisMonth(lang)

    fun filterLastMonth(lang: AppLanguage) = pick(
        lang,
        en = "Last Month",
        bn = "গত মাস",
        hi = "पिछला महीना",
        de = "Letzter Monat",
        fr = "Mois dernier",
        it = "Mese scorso",
        es = "Mes pasado",
        ar = "الشهر الماضي"
    )

    fun filterThisYear(lang: AppLanguage) = pick(
        lang,
        en = "This Year",
        bn = "চলতি বছর",
        hi = "इस वर्ष",
        de = "Dieses Jahr",
        fr = "Cette année",
        it = "Quest'anno",
        es = "Este año",
        ar = "هذا العام"
    )

    fun filterAllTime(lang: AppLanguage) = pick(
        lang,
        en = "All Time",
        bn = "সব সময়",
        hi = "सभी समय",
        de = "Gesamter Zeitraum",
        fr = "Tout le temps",
        it = "Tutto il periodo",
        es = "Todo el tiempo",
        ar = "كل الأوقات"
    )

    fun editTransaction(lang: AppLanguage) = pick(
        lang,
        en = "Edit Transaction",
        bn = "লেনদেন সম্পাদনা করুন",
        hi = "लेनदेन संपादित करें",
        de = "Transaktion bearbeiten",
        fr = "Modifier la transaction",
        it = "Modifica transazione",
        es = "Editar transacción",
        ar = "تعديل المعاملة"
    )

    fun searchTransactions(lang: AppLanguage) = pick(
        lang,
        en = "Search by note, category, account, amount...",
        bn = "কীওয়ার্ড, ক্যাটাগরি, নোট বা টাকা দিয়ে খুঁজুন...",
        hi = "नोट, श्रेणी, खाता, राशि से खोजें...",
        de = "Nach Notiz, Kategorie, Konto, Betrag suchen...",
        fr = "Rechercher par note, catégorie, compte...",
        it = "Cerca per nota, categoria, conto...",
        es = "Buscar por nota, categoría, cuenta...",
        ar = "ابحث بالملاحظة، الفئة، الحساب..."
    )

    fun filterChips(lang: AppLanguage) = pick(
        lang,
        en = "Filters",
        bn = "ফিল্টার",
        hi = "फ़िल्टर",
        de = "Filter",
        fr = "Filtres",
        it = "Filtri",
        es = "Filtros",
        ar = "تصفية"
    )

    fun filterByType(lang: AppLanguage) = pick(
        lang,
        en = "Type",
        bn = "ধরন",
        hi = "प्रकार",
        de = "Typ",
        fr = "Type",
        it = "Tipo",
        es = "Tipo",
        ar = "النوع"
    )

    fun filterByCategory(lang: AppLanguage) = pick(
        lang,
        en = "Category",
        bn = "ক্যাটাগরি",
        hi = "श्रेणी",
        de = "Kategorie",
        fr = "Catégorie",
        it = "Categoria",
        es = "Categoría",
        ar = "الفئة"
    )

    fun filterByAccount(lang: AppLanguage) = pick(
        lang,
        en = "Account",
        bn = "অ্যাকাউন্ট",
        hi = "खाता",
        de = "Konto",
        fr = "Compte",
        it = "Conto",
        es = "Cuenta",
        ar = "الحساب"
    )

    fun allCategories(lang: AppLanguage) = pick(
        lang,
        en = "All Categories",
        bn = "সকল ক্যাটাগরি",
        hi = "सभी श्रेणियाँ",
        de = "Alle Kategorien",
        fr = "Toutes catégories",
        it = "Tutte le categorie",
        es = "Todas categorías",
        ar = "كل الفئات"
    )

    fun allAccounts(lang: AppLanguage) = pick(
        lang,
        en = "All Accounts",
        bn = "সকল অ্যাকাউন্ট",
        hi = "सभी खाते",
        de = "Alle Konten",
        fr = "Tous les comptes",
        it = "Tutti i conti",
        es = "Todas las cuentas",
        ar = "كل الحسابات"
    )

    fun dateRange(lang: AppLanguage) = pick(
        lang,
        en = "Date Range",
        bn = "তারিখ পরিসীমা",
        hi = "तिथि सीमा",
        de = "Zeitraum",
        fr = "Plage de dates",
        it = "Intervallo date",
        es = "Rango de fechas",
        ar = "نطاق التاريخ"
    )

    fun selectDateRange(lang: AppLanguage) = pick(
        lang,
        en = "Select Date Range",
        bn = "তারিখ পরিসীমা নির্বাচন করুন",
        hi = "तिथि सीमा चुनें",
        de = "Zeitraum wählen",
        fr = "Choisir la plage",
        it = "Seleziona periodo",
        es = "Seleccionar rango",
        ar = "اختر النطاق"
    )

    fun allTime(lang: AppLanguage) = filterAllTime(lang)

    fun today(lang: AppLanguage) = pick(
        lang,
        en = "Today",
        bn = "আজ",
        hi = "आज",
        de = "Heute",
        fr = "Aujourd'hui",
        it = "Oggi",
        es = "Hoy",
        ar = "اليوم"
    )

    fun last30Days(lang: AppLanguage) = pick(
        lang,
        en = "Last 30 Days",
        bn = "গত ৩০ দিন",
        hi = "पिछले 30 दिन",
        de = "Letzte 30 Tage",
        fr = "30 derniers jours",
        it = "Ultimi 30 giorni",
        es = "Últimos 30 días",
        ar = "آخر 30 يوماً"
    )

    fun customRange(lang: AppLanguage) = pick(
        lang,
        en = "Custom Range",
        bn = "কাস্টম পরিসীমা",
        hi = "कस्टम सीमा",
        de = "Benutzerdefiniert",
        fr = "Plage personnalisée",
        it = "Personalizzato",
        es = "Personalizado",
        ar = "نطاق مخصص"
    )

    fun startDate(lang: AppLanguage) = pick(
        lang,
        en = "Start Date",
        bn = "শুরুর তারিখ",
        hi = "प्रारंभ तिथि",
        de = "Startdatum",
        fr = "Date de début",
        it = "Data inizio",
        es = "Fecha inicio",
        ar = "تاريخ البدء"
    )

    fun endDate(lang: AppLanguage) = pick(
        lang,
        en = "End Date",
        bn = "শেষ তারিখ",
        hi = "समाप्ति तिथि",
        de = "Enddatum",
        fr = "Date de fin",
        it = "Data fine",
        es = "Fecha fin",
        ar = "تاريخ الانتهاء"
    )

    fun apply(lang: AppLanguage) = pick(
        lang,
        en = "Apply",
        bn = "প্রয়োগ করুন",
        hi = "लागू करें",
        de = "Anwenden",
        fr = "Appliquer",
        it = "Applica",
        es = "Aplicar",
        ar = "تطبيق"
    )

    fun clear(lang: AppLanguage) = pick(
        lang,
        en = "Clear",
        bn = "মুছুন",
        hi = "साफ़ करें",
        de = "Löschen",
        fr = "Effacer",
        it = "Cancella",
        es = "Limpiar",
        ar = "مسح"
    )

    fun clearFilters(lang: AppLanguage) = pick(
        lang,
        en = "Clear Filters",
        bn = "ফিল্টার মুছুন",
        hi = "फ़िल्टर साफ़ करें",
        de = "Filter zurücksetzen",
        fr = "Réinitialiser",
        it = "Azzera filtri",
        es = "Limpiar filtros",
        ar = "مسح التصفية"
    )

    fun noMatchingTransactions(lang: AppLanguage) = pick(
        lang,
        en = "No matching transactions found",
        bn = "কোনো মেলানো লেনদেন পাওয়া যায়নি",
        hi = "कोई मेल खाता लेनदेन नहीं मिला",
        de = "Keine passenden Transaktionen",
        fr = "Aucune transaction correspondante",
        it = "Nessuna transazione corrispondente",
        es = "No hay transacciones coincidentes",
        ar = "لا توجد معاملات مطابقة"
    )

    fun noMatchingTransactionsHint(lang: AppLanguage) = pick(
        lang,
        en = "Try adjusting your search keyword, date range, or category filters.",
        bn = "আপনার অনুসন্ধান, তারিখ পরিসীমা বা ক্যাটাগরি ফিল্টার পরিবর্তন করে দেখুন।",
        hi = "खोज शब्द या फ़िल्टर बदलकर देखें।",
        de = "Passen Sie Suche oder Filter an.",
        fr = "Ajustez votre recherche ou vos filtres.",
        it = "Prova a modificare ricerca o filtri.",
        es = "Ajusta la búsqueda o los filtros.",
        ar = "حاول تعديل كلمات البحث أو الفلاتر."
    )

    fun invalidDateRange(lang: AppLanguage) = pick(
        lang,
        en = "End date cannot be earlier than start date",
        bn = "শেষ তারিখ শুরুর তারিখের আগের হতে পারে না",
        hi = "समाप्ति तिथि प्रारंभ तिथि से पहले नहीं हो सकती",
        de = "Enddatum darf nicht vor Startdatum liegen",
        fr = "La date de fin précède la date de début",
        it = "La data finale precede quella iniziale",
        es = "La fecha final precede a la inicial",
        ar = "لا يمكن أن يسبق تاريخ الانتهاء تاريخ البدء"
    )

    fun activeFilters(count: Int, lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "${count}টি ফিল্টার সক্রিয়"
        AppLanguage.HI -> "$count फ़िल्टर सक्रिय"
        AppLanguage.DE -> "$count Filter aktiv"
        AppLanguage.FR -> "$count filtres actifs"
        AppLanguage.IT -> "$count filtri attivi"
        AppLanguage.ES -> "$count filtros activos"
        AppLanguage.AR -> "$count عوامل تصفية نشطة"
        AppLanguage.EN -> "$count filters active"
    }

    fun invoice(lang: AppLanguage) = pick(
        lang,
        en = "Invoice",
        bn = "ইনভয়েস",
        hi = "चालान",
        de = "Rechnung",
        fr = "Facture",
        it = "Fattura",
        es = "Factura",
        ar = "فاتورة"
    )

    fun transactionInvoice(lang: AppLanguage) = pick(
        lang,
        en = "Transaction Invoice",
        bn = "লেনদেন ইনভয়েস",
        hi = "लेनदेन रसीद",
        de = "Transaktionsbeleg",
        fr = "Reçu de transaction",
        it = "Ricevuta transazione",
        es = "Comprobante",
        ar = "إيصال المعاملة"
    )

    fun officialReceipt(lang: AppLanguage) = pick(
        lang,
        en = "Official Transaction Receipt",
        bn = "অফিসিয়াল লেনদেন রসিদ",
        hi = "आधिकारिक लेनदेन रसीद",
        de = "Offizieller Transaktionsbeleg",
        fr = "Reçu officiel",
        it = "Ricevuta ufficiale",
        es = "Recibo oficial",
        ar = "إيصال رسمي"
    )

    fun invoiceNumber(lang: AppLanguage) = pick(
        lang,
        en = "Invoice No.",
        bn = "ইনভয়েস নং",
        hi = "रसीद सं.",
        de = "Belegnr.",
        fr = "N° facture",
        it = "N. fattura",
        es = "N° factura",
        ar = "رقم الفاتورة"
    )

    fun downloadInvoice(lang: AppLanguage) = pick(
        lang,
        en = "Download Invoice",
        bn = "ইনভয়েস ডাউনলোড করুন",
        hi = "रसीद डाउनलोड करें",
        de = "Beleg herunterladen",
        fr = "Télécharger la facture",
        it = "Scarica ricevuta",
        es = "Descargar factura",
        ar = "تنزيل الفاتورة"
    )

    fun downloadPdf(lang: AppLanguage) = pick(
        lang,
        en = "Download PDF",
        bn = "পিডিএফ ডাউনলোড (PDF)",
        hi = "PDF डाउनलोड करें",
        de = "PDF herunterladen",
        fr = "Télécharger PDF",
        it = "Scarica PDF",
        es = "Descargar PDF",
        ar = "تنزيل PDF"
    )

    fun downloading(lang: AppLanguage) = pick(
        lang,
        en = "Downloading...",
        bn = "ডাউনলোড হচ্ছে...",
        hi = "डाउनलोड हो रहा है...",
        de = "Wird heruntergeladen...",
        fr = "Téléchargement...",
        it = "Scaricamento...",
        es = "Descargando...",
        ar = "جاري التنزيل..."
    )

    fun downloadSuccess(lang: AppLanguage) = pick(
        lang,
        en = "Invoice downloaded successfully!",
        bn = "ইনভয়েস ডাউনলোড সম্পন্ন হয়েছে!",
        hi = "रसीद डाउनलोड हो गई!",
        de = "Beleg heruntergeladen!",
        fr = "Facture téléchargée !",
        it = "Ricevuta scaricata!",
        es = "¡Factura descargada!",
        ar = "تم تنزيل الفاتورة بنجاح!"
    )

    fun downloadFailed(lang: AppLanguage) = pick(
        lang,
        en = "Failed to download invoice",
        bn = "ইনভয়েস ডাউনলোড ব্যর্থ হয়েছে",
        hi = "डाउनलोड विफल रहा",
        de = "Download fehlgeschlagen",
        fr = "Échec du téléchargement",
        it = "Download non riuscito",
        es = "Error al descargar",
        ar = "فشل التنزيل"
    )

    fun shareInvoice(lang: AppLanguage) = pick(
        lang,
        en = "Share Receipt",
        bn = "শেয়ার করুন",
        hi = "साझा करें",
        de = "Teilen",
        fr = "Partager",
        it = "Condividi",
        es = "Compartir",
        ar = "مشاركة"
    )

    fun paymentMethod(lang: AppLanguage) = pick(
        lang,
        en = "Payment Method",
        bn = "পেমেন্ট মাধ্যম",
        hi = "भुगतान माध्यम",
        de = "Zahlungsart",
        fr = "Mode de paiement",
        it = "Metodo di pagamento",
        es = "Método de pago",
        ar = "طريقة الدفع"
    )

    fun destinationAccount(lang: AppLanguage) = pick(
        lang,
        en = "Destination Account",
        bn = "গন্তব্য একাউন্ট",
        hi = "गंतव्य खाता",
        de = "Zielkonto",
        fr = "Compte destinataire",
        it = "Conto di destinazione",
        es = "Cuenta destino",
        ar = "الحساب المستلم"
    )

    fun transactionStatus(lang: AppLanguage) = pick(
        lang,
        en = "Status",
        bn = "স্ট্যাটাস",
        hi = "स्थिति",
        de = "Status",
        fr = "Statut",
        it = "Stato",
        es = "Estado",
        ar = "الحالة"
    )

    fun statusCompleted(lang: AppLanguage) = pick(
        lang,
        en = "Completed",
        bn = "সম্পন্ন",
        hi = "पूर्ण",
        de = "Abgeschlossen",
        fr = "Terminé",
        it = "Completato",
        es = "Completado",
        ar = "مكتمل"
    )

    fun transactionIdLabel(lang: AppLanguage) = pick(
        lang,
        en = "Transaction ID",
        bn = "লেনদেন আইডি",
        hi = "लेनदेन आईडी",
        de = "Transaktions-ID",
        fr = "ID transaction",
        it = "ID transazione",
        es = "ID transacción",
        ar = "معرّف المعاملة"
    )

    fun issuedDate(lang: AppLanguage) = pick(
        lang,
        en = "Issued Date & Time",
        bn = "ইস্যুর তারিখ ও সময়",
        hi = "जारी करने की तिथि",
        de = "Ausstellungsdatum",
        fr = "Date d'émission",
        it = "Data emissione",
        es = "Fecha de emisión",
        ar = "تاريخ الإصدار"
    )

    fun invoiceFooterNotice(lang: AppLanguage) = pick(
        lang,
        en = "Auto-generated transaction invoice & receipt by My Finance.",
        bn = "মাই ফাইন্যান্স দ্বারা প্রস্তুতকৃত স্বয়ংক্রিয় লেনদেন বিবরণী ও রসিদ।",
        hi = "My Finance द्वारा स्वचालित रसीद।",
        de = "Automatisch erstellter Beleg von My Finance.",
        fr = "Reçu généré automatiquement par My Finance.",
        it = "Ricevuta generata automaticamente da My Finance.",
        es = "Recibo generado automáticamente por My Finance.",
        ar = "إيصال مُنشأ تلقائياً بواسطة My Finance."
    )

    fun close(lang: AppLanguage) = pick(
        lang,
        en = "Close",
        bn = "বন্ধ করুন",
        hi = "बंद करें",
        de = "Schließen",
        fr = "Fermer",
        it = "Chiudi",
        es = "Cerrar",
        ar = "إغلاق"
    )

    fun financialSummary(lang: AppLanguage) = pick(
        lang,
        en = "Financial Summary",
        bn = "আর্থিক বিবরণী",
        hi = "वित्तीय सारांश",
        de = "Finanzübersicht",
        fr = "Résumé financier",
        it = "Riepilogo finanziario",
        es = "Resumen financiero",
        ar = "الملخص المالي"
    )

    fun subtotal(lang: AppLanguage) = pick(
        lang,
        en = "Principal Amount",
        bn = "মূল পরিমাণ",
        hi = "मूल राशि",
        de = "Grundbetrag",
        fr = "Montant principal",
        it = "Importo principale",
        es = "Monto principal",
        ar = "المبلغ الأساسي"
    )

    fun processingFee(lang: AppLanguage) = pick(
        lang,
        en = "Processing Fee",
        bn = "প্রসেসিং ফি",
        hi = "प्रोसेसिंग शुल्क",
        de = "Bearbeitungsgebühr",
        fr = "Frais de traitement",
        it = "Commissione",
        es = "Comisión",
        ar = "رسوم المعالجة"
    )

    fun taxVat(lang: AppLanguage) = pick(
        lang,
        en = "VAT / Tax",
        bn = "ভ্যাট / কর (VAT)",
        hi = "कर / VAT",
        de = "MwSt. / Steuer",
        fr = "TVA / Taxe",
        it = "IVA / Tasse",
        es = "IVA / Impuesto",
        ar = "الضريبة"
    )

    fun netSettled(lang: AppLanguage) = pick(
        lang,
        en = "Net Settled",
        bn = "মোট পরিশোধিত",
        hi = "कुल भुगतान",
        de = "Gesamtbetrag",
        fr = "Total réglé",
        it = "Totale saldato",
        es = "Total pagado",
        ar = "الصافي المدفوع"
    )

    fun freeAmount(lang: AppLanguage) = pick(
        lang,
        en = "৳ 0.00 (Free)",
        bn = "৳ ০.০০ (ফ্রি)",
        hi = "৳ 0.00 (मुफ़्त)",
        de = "৳ 0.00 (Kostenlos)",
        fr = "৳ 0.00 (Gratuit)",
        it = "৳ 0.00 (Gratuito)",
        es = "৳ 0.00 (Gratis)",
        ar = "৳ 0.00 (مجاني)"
    )

    fun taxExempt(lang: AppLanguage) = pick(
        lang,
        en = "Exempt (0%)",
        bn = "অব্যাহতিপ্রাপ্ত (0%)",
        hi = "कर मुक्त (0%)",
        de = "Steuerfrei (0%)",
        fr = "Exonéré (0%)",
        it = "Esente (0%)",
        es = "Exento (0%)",
        ar = "معفى (0%)"
    )

    fun scanToVerify(lang: AppLanguage) = pick(
        lang,
        en = "Verification QR & Security Code",
        bn = "যাচাইকরণ কিউআর ও নিরাপত্তা বারকোড",
        hi = "सत्यापन QR कोड",
        de = "Verifizierungs-QR-Code",
        fr = "QR de vérification",
        it = "QR di verifica",
        es = "QR de verificación",
        ar = "رمز التحقق QR"
    )

    fun copyInvoiceNumber(lang: AppLanguage) = pick(
        lang,
        en = "Copy Invoice Number",
        bn = "ইনভয়েস নম্বর কপি করুন",
        hi = "रसीद नंबर कॉपी करें",
        de = "Belegnummer kopieren",
        fr = "Copier le numéro",
        it = "Copia numero",
        es = "Copiar número",
        ar = "نسخ رقم الفاتورة"
    )

    fun invoiceNumberCopied(lang: AppLanguage) = pick(
        lang,
        en = "Invoice number copied to clipboard!",
        bn = "ইনভয়েস নম্বর কপি করা হয়েছে!",
        hi = "रसीद नंबर कॉपी हो गया!",
        de = "Belegnummer kopiert!",
        fr = "Numéro copié !",
        it = "Numero copiato!",
        es = "¡Número copiado!",
        ar = "تم نسخ رقم الفاتورة!"
    )

    fun openPdf(lang: AppLanguage) = pick(
        lang,
        en = "View PDF",
        bn = "পিডিএফ দেখুন",
        hi = "PDF देखें",
        de = "PDF ansehen",
        fr = "Voir le PDF",
        it = "Vedi PDF",
        es = "Ver PDF",
        ar = "عرض PDF"
    )

    fun digitalReceipt(lang: AppLanguage) = pick(
        lang,
        en = "Digital Transaction Voucher",
        bn = "ডিজিটাল লেনদেন ভাউচার",
        hi = "डिजिटल वाउचर",
        de = "Digitaler Beleg",
        fr = "Bon numérique",
        it = "Ricevuta digitale",
        es = "Comprobante digital",
        ar = "قسيمة رقمية"
    )

    fun biometricSecurity(lang: AppLanguage) = pick(
        lang,
        en = "Biometric Security",
        bn = "বায়োমেট্রিক নিরাপত্তা",
        hi = "बायोमेट्रिक सुरक्षा",
        de = "Biometrische Sicherheit",
        fr = "Sécurité biométrique",
        it = "Sicurezza biometrica",
        es = "Seguridad biométrica",
        ar = "الأمان البيومتري"
    )

    fun biometricLock(lang: AppLanguage) = pick(
        lang,
        en = "Fingerprint & Face Lock",
        bn = "ফিঙ্গারপ্রিন্ট ও ফেস লক",
        hi = "फ़िंगरप्रिंट और फ़ेस लॉक",
        de = "Fingerabdruck & Gesichtssperre",
        fr = "Empreinte et visage",
        it = "Impronta e volto",
        es = "Huella y rostro",
        ar = "بصمة الإصبع والوجه"
    )

    fun biometricLockDesc(lang: AppLanguage) = pick(
        lang,
        en = "Protect your financial data using biometric authentication",
        bn = "আপনার আর্থিক তথ্য সুরক্ষিত রাখতে বায়োমেট্রিক অথেন্টিকেশন ব্যবহার করুন",
        hi = "बायोमेट्रिक सुरक्षा से अपना डेटा सुरक्षित रखें",
        de = "Schützen Sie Ihre Finanzdaten per Biometrie",
        fr = "Protégez vos données par biométrie",
        it = "Proteggi i tuoi dati con la biometria",
        es = "Protege tus datos financieros con biometría",
        ar = "احمِ بياناتك المالية عبر المصادقة البيومترية"
    )

    fun unlockWithBiometrics(lang: AppLanguage) = pick(
        lang,
        en = "Unlock with Biometrics",
        bn = "বায়োমেট্রিক দিয়ে আনলক করুন",
        hi = "बायोमेट्रिक से अनलॉक करें",
        de = "Biometrisch entsperren",
        fr = "Déverrouiller par biométrie",
        it = "Sblocca con biometria",
        es = "Desbloquear con biometría",
        ar = "فتح بالبصمة"
    )

    fun appLocked(lang: AppLanguage) = pick(
        lang,
        en = "App is Locked",
        bn = "অ্যাপটি লক করা আছে",
        hi = "ऐप लॉक है",
        de = "App ist gesperrt",
        fr = "Application verrouillée",
        it = "App bloccata",
        es = "App bloqueada",
        ar = "التطبيق مقفل"
    )

    fun appLockedSubtitle(lang: AppLanguage) = pick(
        lang,
        en = "Scan your fingerprint or face to view your personal finance data",
        bn = "ব্যক্তিগত আর্থিক তথ্য দেখতে আপনার আঙুলের ছাপ বা মুখমণ্ডল স্ক্যান করুন",
        hi = "वित्तीय डेटा देखने के लिए फिंगरप्रिंट या चेहरा स्कैन करें",
        de = "Scannen Sie Ihren Fingerabdruck oder Ihr Gesicht",
        fr = "Scannez votre empreinte ou votre visage",
        it = "Scansiona impronta o volto per accedere",
        es = "Escanea tu huella o rostro para continuar",
        ar = "امسح بصمتك أو وجهك لعرض بياناتك"
    )

    fun biometricPromptTitle(lang: AppLanguage) = pick(
        lang,
        en = "Unlock My Finance",
        bn = "মাই ফাইন্যান্স আনলক করুন",
        hi = "My Finance अनलॉक करें",
        de = "My Finance entsperren",
        fr = "Déverrouiller My Finance",
        it = "Sblocca My Finance",
        es = "Desbloquear My Finance",
        ar = "فتح My Finance"
    )

    fun biometricPromptSubtitle(lang: AppLanguage) = pick(
        lang,
        en = "Scan fingerprint or face to access financial data",
        bn = "আর্থিক তথ্য দেখতে ফিঙ্গারপ্রিন্ট বা ফেস স্ক্যান করুন",
        hi = "प्रवेश के लिए बायोमेट्रिक सत्यापन करें",
        de = "Für Zugriff Fingerabdruck oder Gesicht scannen",
        fr = "Vérifiez votre identité",
        it = "Verifica la tua identità",
        es = "Verifica tu identidad",
        ar = "تحقق من هويتك للدخول"
    )

    fun biometricPromptNegative(lang: AppLanguage) = cancel(lang)

    fun biometricAuthSuccess(lang: AppLanguage) = pick(
        lang,
        en = "Authentication successful",
        bn = "অথেন্টিকেশন সফল হয়েছে",
        hi = "सत्यापन सफल",
        de = "Authentifizierung erfolgreich",
        fr = "Authentification réussie",
        it = "Autenticazione riuscita",
        es = "Autenticación exitosa",
        ar = "تم التحقق بنجاح"
    )

    fun biometricAuthFailed(lang: AppLanguage) = pick(
        lang,
        en = "Biometric not recognized, try again",
        bn = "বায়োমেট্রিক মেলেনি, আবার চেষ্টা করুন",
        hi = "पहचान नहीं हो सकी, पुनः प्रयास करें",
        de = "Biometrie nicht erkannt, erneut versuchen",
        fr = "Biométrie non reconnue, réessayez",
        it = "Biometria non riconosciuta, riprova",
        es = "Biometría no reconocida, intenta de nuevo",
        ar = "لم يتم التعرف على البصمة، حاول مجدداً"
    )

    fun biometricNotAvailable(lang: AppLanguage) = pick(
        lang,
        en = "Biometric sensor is not available on this device",
        bn = "এই ডিভাইসে বায়োমেট্রিক সেন্সর সক্রিয় নেই",
        hi = "इस डिवाइस पर बायोमेट्रिक उपलब्ध नहीं है",
        de = "Kein biometrischer Sensor verfügbar",
        fr = "Capteur biométrique indisponible",
        it = "Sensore biometrico non disponibile",
        es = "Sensor biométrico no disponible",
        ar = "المستشعر البيومتري غير متوفر"
    )

    fun biometricNotEnrolled(lang: AppLanguage) = pick(
        lang,
        en = "No biometric credentials enrolled in device settings",
        bn = "ডিভাইসের সেটিংসে কোনো ফিঙ্গারপ্রিন্ট বা ফেস রেজিস্টার করা নেই",
        hi = "डिवाइस सेटिंग्स में कोई बायोमेट्रिक दर्ज नहीं है",
        de = "Keine Biometrie in den Geräteeinstellungen hinterlegt",
        fr = "Aucune donnée biométrique enregistrée",
        it = "Nessuna credenziale biometrica registrata",
        es = "No hay datos biométricos registrados",
        ar = "لا توجد بصمات مسجلة في إعدادات الجهاز"
    )

    fun biometricEnabledSuccess(lang: AppLanguage) = pick(
        lang,
        en = "Biometric security enabled",
        bn = "বায়োমেট্রিক নিরাপত্তা সক্রিয় করা হয়েছে",
        hi = "बायोमेट्रिक सुरक्षा चालू हुई",
        de = "Biometrische Sicherheit aktiviert",
        fr = "Sécurité biométrique activée",
        it = "Sicurezza biometrica attivata",
        es = "Seguridad biométrica activada",
        ar = "تم تفعيل الأمان البيومتري"
    )

    fun biometricDisabledSuccess(lang: AppLanguage) = pick(
        lang,
        en = "Biometric security disabled",
        bn = "বায়োমেট্রিক নিরাপত্তা বন্ধ করা হয়েছে",
        hi = "बायोमेट्रिक सुरक्षा बंद हुई",
        de = "Biometrische Sicherheit deaktiviert",
        fr = "Sécurité biométrique désactivée",
        it = "Sicurezza biometrica disattivata",
        es = "Seguridad biométrica desactivada",
        ar = "تم إيقاف الأمان البيومتري"
    )

    fun lockAppNow(lang: AppLanguage) = pick(
        lang,
        en = "Lock App Now",
        bn = "অ্যাপ লক করুন",
        hi = "अभी ऐप लॉक करें",
        de = "App jetzt sperren",
        fr = "Verrouiller maintenant",
        it = "Blocca app ora",
        es = "Bloquear app ahora",
        ar = "قفل التطبيق الآن"
    )

    fun securitySettings(lang: AppLanguage) = pick(
        lang,
        en = "Security & Biometrics",
        bn = "নিরাপত্তা ও বায়োমেট্রিক",
        hi = "सुरक्षा और बायोमेट्रिक",
        de = "Sicherheit & Biometrie",
        fr = "Sécurité et biométrie",
        it = "Sicurezza e biometria",
        es = "Seguridad y biometría",
        ar = "الأمان والبيومتري"
    )

    fun testBiometrics(lang: AppLanguage) = pick(
        lang,
        en = "Test Biometric Prompt",
        bn = "বায়োমেট্রিক টেস্ট করুন",
        hi = "बायोमेट्रिक जांचें",
        de = "Biometrie testen",
        fr = "Tester la biométrie",
        it = "Testa biometria",
        es = "Probar biometría",
        ar = "اختبار البصمة"
    )

    fun backupUnlock(lang: AppLanguage) = pick(
        lang,
        en = "Unlock with Backup PIN",
        bn = "ব্যাকআপ পিন দিয়ে আনলক",
        hi = "पिन से अनलॉक करें",
        de = "Mit Backup-PIN entsperren",
        fr = "Déverrouiller par code PIN",
        it = "Sblocca con PIN",
        es = "Desbloquear con PIN",
        ar = "فتح برمز PIN الاحتياطي"
    )

    fun sensorStatus(lang: AppLanguage) = pick(
        lang,
        en = "Biometric Sensor Status",
        bn = "বায়োমেট্রিক সেন্সর স্ট্যাটাস",
        hi = "सेंसर स्थिति",
        de = "Sensorstatus",
        fr = "État du capteur",
        it = "Stato sensore",
        es = "Estado del sensor",
        ar = "حالة المستشعر"
    )

    fun sensorReady(lang: AppLanguage) = pick(
        lang,
        en = "Biometric Sensor Ready (Fingerprint / Face)",
        bn = "বায়োমেট্রিক সেন্সর প্রস্তুত (Fingerprint / Face)",
        hi = "बायोमेट्रिक सेंसर तैयार है",
        de = "Sensor bereit (Fingerabdruck / Gesicht)",
        fr = "Capteur prêt (Empreinte / Visage)",
        it = "Sensore pronto (Impronta / Volto)",
        es = "Sensor listo (Huella / Rostro)",
        ar = "المستشعر جاهز"
    )

    fun editWallet(lang: AppLanguage) = pick(
        lang,
        en = "Edit Wallet & Bank",
        bn = "ওয়ালেট ও ব্যাংক সম্পাদনা",
        hi = "वॉलेट और बैंक संपादित करें",
        de = "Konto bearbeiten",
        fr = "Modifier le portefeuille",
        it = "Modifica portafoglio",
        es = "Editar billetera",
        ar = "تعديل المحفظة والبنك"
    )

    fun walletStatement(lang: AppLanguage) = pick(
        lang,
        en = "Wallet Transaction Statement",
        bn = "ওয়ালেট লেনদেন স্টেটমেন্ট",
        hi = "वॉलेट विवरण",
        de = "Kontoauszug",
        fr = "Relevé du portefeuille",
        it = "Estratto portafoglio",
        es = "Extracto de billetera",
        ar = "كشف معاملات المحفظة"
    )

    fun editLoan(lang: AppLanguage) = pick(
        lang,
        en = "Edit Loan / Debt",
        bn = "ঋণ / ধার সম্পাদনা",
        hi = "ऋण संपादित करें",
        de = "Kredit bearbeiten",
        fr = "Modifier le prêt",
        it = "Modifica prestito",
        es = "Editar préstamo",
        ar = "تعديل القرض"
    )

    fun loanStatement(lang: AppLanguage) = pick(
        lang,
        en = "Loan & Repayment Statement",
        bn = "ঋণ ও পরিশোধের স্টেটমেন্ট",
        hi = "ऋण भुगतान विवरण",
        de = "Kreditübersicht",
        fr = "Relevé du prêt",
        it = "Estratto prestito",
        es = "Detalle de préstamo",
        ar = "كشف القرض والسداد"
    )

    fun monthly(lang: AppLanguage) = pick(
        lang,
        en = "Monthly",
        bn = "মাসিক",
        hi = "मासिक",
        de = "Monatlich",
        fr = "Mensuel",
        it = "Mensile",
        es = "Mensual",
        ar = "شهري"
    )

    fun weekly(lang: AppLanguage) = pick(
        lang,
        en = "Weekly",
        bn = "সাপ্তাহিক",
        hi = "साप्ताहिक",
        de = "Wöchentlich",
        fr = "Hebdomadaire",
        it = "Settimanale",
        es = "Semanal",
        ar = "أسبوعي"
    )

    fun yearly(lang: AppLanguage) = pick(
        lang,
        en = "Yearly",
        bn = "বাৎসরিক",
        hi = "वार्षिक",
        de = "Jährlich",
        fr = "Annuel",
        it = "Annuale",
        es = "Anual",
        ar = "سنوي"
    )

    fun custom(lang: AppLanguage) = pick(
        lang,
        en = "Custom",
        bn = "কাস্টম",
        hi = "कस्टम",
        de = "Benutzerdef.",
        fr = "Personnalisé",
        it = "Personalizzato",
        es = "Personalizado",
        ar = "مخصص"
    )

    fun exportPdf(lang: AppLanguage) = pick(
        lang,
        en = "PDF Report",
        bn = "PDF রিপোর্ট",
        hi = "PDF रिपोर्ट",
        de = "PDF-Bericht",
        fr = "Rapport PDF",
        it = "Report PDF",
        es = "Informe PDF",
        ar = "تقرير PDF"
    )

    fun exportJpg(lang: AppLanguage) = pick(
        lang,
        en = "JPG Image",
        bn = "JPG ছবি",
        hi = "JPG छवि",
        de = "JPG-Bild",
        fr = "Image JPG",
        it = "Immagine JPG",
        es = "Imagen JPG",
        ar = "صورة JPG"
    )

    fun exportExcel(lang: AppLanguage) = "Excel (CSV)"

    fun incomeOnly(lang: AppLanguage) = pick(
        lang,
        en = "Income Only",
        bn = "শুধু আয়",
        hi = "केवल आय",
        de = "Nur Einnahmen",
        fr = "Revenus uniquement",
        it = "Solo entrate",
        es = "Solo ingresos",
        ar = "الدخل فقط"
    )

    fun expenseOnly(lang: AppLanguage) = pick(
        lang,
        en = "Expense Only",
        bn = "শুধু ব্যয়",
        hi = "केवल खर्च",
        de = "Nur Ausgaben",
        fr = "Dépenses uniquement",
        it = "Solo spese",
        es = "Solo gastos",
        ar = "المصروفات فقط"
    )

    fun bothIncomeExpense(lang: AppLanguage) = pick(
        lang,
        en = "Both (Income & Expense)",
        bn = "উভয় (আয় ও ব্যয়)",
        hi = "दोनों (आय और खर्च)",
        de = "Beide (Einnahmen & Ausgaben)",
        fr = "Les deux",
        it = "Entrambi",
        es = "Ambos",
        ar = "كلاهما"
    )

    fun searchReportPlaceholder(lang: AppLanguage) = pick(
        lang,
        en = "Search report by note, category, account, amount...",
        bn = "রিপোর্টে যেকোনো কিছু খুঁজুন (নোট, ক্যাটাগরি, অ্যাকাউন্ট, টাকা)...",
        hi = "रिपोर्ट में खोजें...",
        de = "Bericht durchsuchen...",
        fr = "Rechercher dans le rapport...",
        it = "Cerca nel report...",
        es = "Buscar en el informe...",
        ar = "البحث في التقرير..."
    )

    fun totalInflow(lang: AppLanguage) = pick(
        lang,
        en = "Total Inflow (Credits)",
        bn = "মোট প্রাপ্তি / জমা",
        hi = "कुल आवक",
        de = "Gesamtzufluss",
        fr = "Entrées totales",
        it = "Entrate totali",
        es = "Ingresos totales",
        ar = "إجمالي التدفقات الداخلة"
    )

    fun totalOutflow(lang: AppLanguage) = pick(
        lang,
        en = "Total Outflow (Debits)",
        bn = "মোট খরচ / প্রস্থান",
        hi = "कुल निकासी",
        de = "Gesamtabfluss",
        fr = "Sorties totales",
        it = "Uscite totali",
        es = "Salidas totales",
        ar = "إجمالي التدفقات الخارجة"
    )

    fun bankName(lang: AppLanguage) = pick(
        lang,
        en = "Bank or Account Name",
        bn = "ব্যাংক বা অ্যাকাউন্টের নাম",
        hi = "बैंक या खाते का नाम",
        de = "Bank- oder Kontoname",
        fr = "Nom de banque ou compte",
        it = "Nome banca o conto",
        es = "Nombre de banco o cuenta",
        ar = "اسم البنك أو الحساب"
    )

    fun bankNameBn(lang: AppLanguage) = pick(
        lang,
        en = "Bengali Name (e.g. BRAC Bank, DBBL)",
        bn = "বাংলা নাম (যেমন: ব্র্যাক ব্যাংক, ডিবিবিএল)",
        hi = "स्थानीय नाम (उदा. SBI, HDFC)",
        de = "Lokaler Name",
        fr = "Nom local",
        it = "Nome locale",
        es = "Nombre local",
        ar = "الاسم المحلي"
    )

    // ---- Auto-Sync (SMS & Bank Notification Sync) ----

    fun autoSyncTitle(lang: AppLanguage) = pick(
        lang,
        en = "Auto-Sync Hub",
        bn = "অটো-সিংক (ব্যাংক ও এমএফএস)",
        hi = "ऑटो-सिंक हब",
        de = "Auto-Sync Hub",
        fr = "Synchro automatique",
        it = "Sincronizzazione auto",
        es = "Sincronización auto",
        ar = "المزامنة التلقائية"
    )

    fun autoSyncSubtitle(lang: AppLanguage) = pick(
        lang,
        en = "100% offline • Real-time bank & MFS notification sync",
        bn = "১০০% অফলাইন • নোটিফিকেশন থেকে সরাসরি ওয়ালেট আপডেট",
        hi = "100% ऑफ़लाइन • रियल-टाइम बैंक अलर्ट सिंक",
        de = "100% offline • Echtzeit-Benachrichtigungssync",
        fr = "100% hors ligne • Synchro des alertes en direct",
        it = "100% offline • Sincronizzazione avvisi in tempo reale",
        es = "100% sin conexión • Alertas en tiempo real",
        ar = "يعمل دون إنترنت • مزامنة إشعارات البنك"
    )

    fun autoSyncActive(lang: AppLanguage) = pick(
        lang,
        en = "Live Active",
        bn = "রিয়েল-টাইম সক্রিয়",
        hi = "लाइव सक्रिय",
        de = "Aktiv",
        fr = "Actif",
        it = "Attivo",
        es = "Activo",
        ar = "نشط الآن"
    )

    fun autoSyncNeedsAccess(lang: AppLanguage) = pick(
        lang,
        en = "Access Required",
        bn = "অনুমতি প্রয়োজন",
        hi = "अनुमति आवश्यक",
        de = "Zugriff erforderlich",
        fr = "Accès requis",
        it = "Accesso richiesto",
        es = "Acceso requerido",
        ar = "مطلوب إذن الوصول"
    )

    fun autoSyncPaused(lang: AppLanguage) = pick(
        lang,
        en = "Paused",
        bn = "বিরত আছে",
        hi = "रुका हुआ",
        de = "Pausiert",
        fr = "En pause",
        it = "In pausa",
        es = "Pausado",
        ar = "متوقف مؤقتاً"
    )

    fun enableAutoSync(lang: AppLanguage) = pick(
        lang,
        en = "Enable Auto-Sync",
        bn = "অটো-সিংক চালু করুন",
        hi = "ऑटो-सिंक चालू करें",
        de = "Auto-Sync aktivieren",
        fr = "Activer Auto-Sync",
        it = "Attiva Auto-Sync",
        es = "Activar Auto-Sync",
        ar = "تفعيل المزامنة التلقائية"
    )

    fun enableAutoSyncDesc(lang: AppLanguage) = pick(
        lang,
        en = "Detect bKash, Nagad, Rocket & bank alerts automatically",
        bn = "bKash, Nagad, Rocket ও ব্যাংকের নোটিফিকেশন স্বয়ংক্রিয়ভাবে শনাক্ত করুন",
        hi = "बैंक और वॉलेट अलर्ट अपने आप पहचानें",
        de = "Bankbenachrichtigungen automatisch erkennen",
        fr = "Détecter les alertes bancaires automatiquement",
        it = "Rileva automaticamente gli avvisi bancari",
        es = "Detectar alertas bancarias automáticamente",
        ar = "اكتشاف إشعارات البنوك تلقائياً"
    )

    fun autoPostHighConfidence(lang: AppLanguage) = pick(
        lang,
        en = "Auto-Post High Confidence",
        bn = "সরাসরি ওয়ালেটে যোগ (Auto-Post)",
        hi = "ऑटो-पोस्ट (उच्च सटीकता)",
        de = "Automatisch buchen",
        fr = "Ajout automatique",
        it = "Inserimento automatico",
        es = "Registro automático",
        ar = "إضافة تلقائية عند التأكد"
    )

    fun autoPostHighConfidenceDesc(lang: AppLanguage) = pick(
        lang,
        en = "Automatically post ≥80% confidence matched non-transfer alerts",
        bn = "নিশ্চিত মিল (≥৮০%) ও ওয়ালেট ম্যাপ থাকলে অনুমতি ছাড়াই যোগ হবে",
        hi = "≥80% मिलान वाले अलर्ट स्वतः जोड़ें",
        de = "Alarme mit ≥80% Übereinstimmung automatisch buchen",
        fr = "Ajouter automatiquement les alertes fiables à ≥80%",
        it = "Registra automaticamente avvisi affidabili ≥80%",
        es = "Registrar alertas con confianza ≥80%",
        ar = "تسجيل التنبيهات المؤكدة ≥80% تلقائياً"
    )

    fun instantActionAlerts(lang: AppLanguage) = pick(
        lang,
        en = "1-Tap Action Alerts",
        bn = "১-ট্যাপ নোটিফিকেশন অ্যালার্ট",
        hi = "1-टैप एक्शन अलर्ट",
        de = "1-Tipp-Benachrichtigungen",
        fr = "Alertes 1-Tap",
        it = "Avvisi rapidi 1-Tap",
        es = "Alertas de 1 toque",
        ar = "تنبيهات بلمسة واحدة"
    )

    fun instantActionAlertsDesc(lang: AppLanguage) = pick(
        lang,
        en = "Approve or ignore detected transactions right from notification shade",
        bn = "নোটিফিকেশন থেকেই সরাসরি 'যোগ করুন' বা 'বাতিল' করুন",
        hi = "नोटिफिकेशन से ही स्वीकार या अस्वीकार करें",
        de = "Direkt aus der Benachrichtigung bestätigen",
        fr = "Approuver depuis la notification",
        it = "Approva direttamente dalla notifica",
        es = "Aprobar directamente desde la notificación",
        ar = "الموافقة من شريط الإشعارات مباشرة"
    )

    fun grantNotificationAccess(lang: AppLanguage) = pick(
        lang,
        en = "Grant Notification Access",
        bn = "নোটিফিকেশন অ্যাক্সেস দিন",
        hi = "नोटिफिकेशन अनुमति दें",
        de = "Benachrichtigungszugriff erteilen",
        fr = "Autoriser les notifications",
        it = "Consenti accesso notifiche",
        es = "Permitir notificaciones",
        ar = "منح صلاحية الإشعارات"
    )

    fun notificationPermissionBtn(lang: AppLanguage) = pick(
        lang,
        en = "Allow Instant Alerts",
        bn = "অ্যালার্ট অনুমতি দিন",
        hi = "तुरंत अलर्ट अनुमति दें",
        de = "Sofort-Alarme erlauben",
        fr = "Autoriser les alertes",
        it = "Consenti avvisi",
        es = "Permitir alertas",
        ar = "السماح بالتنبيهات الفورية"
    )

    fun autoSyncPrivacyNote(lang: AppLanguage) = pick(
        lang,
        en = "Privacy First: No SMS permission required, all parsing runs on-device. OTP, PIN & promo alerts are automatically blocked.",
        bn = "গোপনীয়তা সুরক্ষিত: কোনো SMS পারমিশন নেই, কোনো ডেটা সার্ভারে যায় না। OTP, PIN ও প্রোমোশনাল মেসেজ স্বয়ংক্রিয়ভাবে বাদ দেওয়া হয়।",
        hi = "गोपनीयता सुरक्षित: कोई SMS अनुमति नहीं, सभी डेटा डिवाइस पर ही रहता है।",
        de = "Datenschutz: Keine SMS-Berechtigung nötig, alles bleibt auf dem Gerät.",
        fr = "Confidentialité : aucune permission SMS, tout reste sur l'appareil.",
        it = "Privacy: nessun permesso SMS, tutto resta sul dispositivo.",
        es = "Privacidad: sin permisos de SMS, todo se procesa en el dispositivo.",
        ar = "الخصوصية أولاً: بدون إذن رسائل SMS، يتم التحليل محلياً."
    )

    fun pendingQueue(lang: AppLanguage) = pick(
        lang,
        en = "Pending",
        bn = "অপেক্ষমাণ",
        hi = "लंबित",
        de = "Ausstehend",
        fr = "En attente",
        it = "In sospeso",
        es = "Pendiente",
        ar = "قيد الانتظار"
    )

    fun pasteSmsTab(lang: AppLanguage) = pick(
        lang,
        en = "Paste SMS",
        bn = "SMS পেস্ট / টেস্ট",
        hi = "SMS पेस्ट करें",
        de = "SMS einfügen",
        fr = "Coller SMS",
        it = "Incolla SMS",
        es = "Pegar SMS",
        ar = "لصق رسالة SMS"
    )

    fun settingsAndHistory(lang: AppLanguage) = navSettings(lang)

    fun approveAllMatched(lang: AppLanguage) = pick(
        lang,
        en = "Approve All Matched",
        bn = "সব মেলানো যোগ করুন",
        hi = "सभी स्वीकृत करें",
        de = "Alle passenden bestätigen",
        fr = "Tout approuver",
        it = "Approva tutti",
        es = "Aprobar todos",
        ar = "الموافقة على الكل"
    )

    fun approveAndAdd(lang: AppLanguage) = pick(
        lang,
        en = "Approve",
        bn = "যোগ করুন",
        hi = "स्वीकृत करें",
        de = "Bestätigen",
        fr = "Approuver",
        it = "Approva",
        es = "Aprobar",
        ar = "موافقة"
    )

    fun reconcileAndAdd(lang: AppLanguage) = pick(
        lang,
        en = "Sync Balance & Add",
        bn = "ব্যালেন্স মিলিয়ে যোগ",
        hi = "बैलेंस सिंक करें",
        de = "Abgleichen & hinzufügen",
        fr = "Synchroniser et ajouter",
        it = "Sincronizza e aggiungi",
        es = "Sincronizar y añadir",
        ar = "مزامنة وإضافة"
    )

    fun dismiss(lang: AppLanguage) = pick(
        lang,
        en = "Dismiss",
        bn = "বাদ দিন",
        hi = "हटाएं",
        de = "Verwerfen",
        fr = "Ignorer",
        it = "Ignora",
        es = "Descartar",
        ar = "تجاهل"
    )

    fun clearHistory(lang: AppLanguage) = pick(
        lang,
        en = "Clear History",
        bn = "ইতিহাস মুছুন",
        hi = "इतिहास साफ़ करें",
        de = "Verlauf löschen",
        fr = "Effacer l'historique",
        it = "Cancella cronologia",
        es = "Borrar historial",
        ar = "مسح السجل"
    )

    fun noPendingTransactions(lang: AppLanguage) = pick(
        lang,
        en = "No pending bank or MFS transactions",
        bn = "কোনো অপেক্ষমাণ ব্যাংক/MFS লেনদেন নেই",
        hi = "कोई लंबित लेनदेन नहीं",
        de = "Keine ausstehenden Transaktionen",
        fr = "Aucune transaction en attente",
        it = "Nessuna transazione in sospeso",
        es = "Sin transacciones pendientes",
        ar = "لا توجد معاملات معلقة"
    )

    fun noPendingHint(lang: AppLanguage) = pick(
        lang,
        en = "New bank or bKash/Nagad alerts will appear here in real time, or paste an alert in the Paste SMS tab.",
        bn = "নতুন ব্যাংক বা বিকাশ/নগদ নোটিফিকেশন এলে এখানে দেখা যাবে। অথবা 'SMS পেস্ট' ট্যাব থেকে SMS যোগ করুন।",
        hi = "नए बैंक अलर्ट यहाँ दिखाई देंगे।",
        de = "Neue Bankbenachrichtigungen erscheinen hier automatisch.",
        fr = "Les nouvelles alertes bancaires apparaîtront ici.",
        it = "I nuovi avvisi bancari appariranno qui.",
        es = "Las nuevas alertas bancarias aparecerán aquí.",
        ar = "ستظهر إشعارات البنوك الجديدة هنا تلقائياً."
    )

    fun pendingBannerTitle(count: Int, lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "${CurrencyFormatter.toBengaliDigits(count.toString())}টি নতুন ব্যাংক/MFS লেনদেন পাওয়া গেছে"
        AppLanguage.HI -> "$count नए बैंक अलर्ट तैयार"
        AppLanguage.DE -> "$count neue Bankbenachrichtigung(en)"
        AppLanguage.FR -> "$count alerte(s) bancaire(s) en attente"
        AppLanguage.IT -> "$count avvisi bancari in attesa"
        AppLanguage.ES -> "$count alerta(s) bancaria(s) lista(s)"
        AppLanguage.AR -> "$count تنبيه بنكي جاهز"
        AppLanguage.EN -> "$count pending bank/MFS alert${if (count > 1) "s" else ""} ready"
    }

    fun pendingBannerSubtitle(lang: AppLanguage) = pick(
        lang,
        en = "Tap to review, match wallets & update balances",
        bn = "রিভিউ করে ১-ট্যাপে ওয়ালেটে যোগ করতে ট্যাপ করুন",
        hi = "समीक्षा करने और जोड़ने के लिए टैप करें",
        de = "Tippen zum Prüfen und Übernehmen",
        fr = "Appuyez pour vérifier et ajouter",
        it = "Tocca per verificare e aggiungere",
        es = "Toca para revisar y actualizar",
        ar = "اضغط للمراجعة وتحديث الرصيد"
    )

    fun last4DigitsLabel(lang: AppLanguage) = pick(
        lang,
        en = "Account/Card Last 4 Digits (Optional)",
        bn = "অ্যাকাউন্ট/কার্ডের শেষ ৪ ডিজিট (ঐচ্ছিক)",
        hi = "अंतिम 4 अंक (वैकल्पिक)",
        de = "Letzte 4 Ziffern (Optional)",
        fr = "4 derniers chiffres (Optionnel)",
        it = "Ultime 4 cifre (Opzionale)",
        es = "Últimos 4 dígitos (Opcional)",
        ar = "آخر 4 أرقام (اختياري)"
    )

    fun senderKeywordsLabel(lang: AppLanguage) = pick(
        lang,
        en = "SMS/Sender Keywords (comma-separated)",
        bn = "SMS/নোটিফিকেশন কীওয়ার্ড (কমা দিয়ে)",
        hi = "प्रमुख शब्द (कॉमा से अलग)",
        de = "Absender-Stichwörter (Komma-getrennt)",
        fr = "Mots-clés expéditeur (séparés par virgule)",
        it = "Parole chiave mittente (separate da virgola)",
        es = "Palabras clave del remitente",
        ar = "كلمات المرسل المفتاحية"
    )

    fun parseAndQueue(lang: AppLanguage) = pick(
        lang,
        en = "Parse & Add to Queue",
        bn = "বিশ্লেষণ করে অপেক্ষমাণ তালিকায় যোগ",
        hi = "विश्लेषण करें और जोड़ें",
        de = "Analysieren & einreihen",
        fr = "Analyser et ajouter",
        it = "Analizza e aggiungi",
        es = "Analizar y añadir",
        ar = "تحليل وإضافة"
    )

    fun bankSmsHint(lang: AppLanguage) = pick(
        lang,
        en = "Paste a bKash, Nagad, or bank SMS/alert here...",
        bn = "এখানে ব্যাংক বা বিকাশ/নগদের মেসেজ পেস্ট করুন...",
        hi = "यहाँ बैंक SMS पेस्ट करें...",
        de = "Bank-SMS oder Benachrichtigung hier einfügen...",
        fr = "Collez un SMS bancaire ici...",
        it = "Incolla qui un SMS bancario...",
        es = "Pega un SMS bancario aquí...",
        ar = "الصق رسالة البنك هنا..."
    )

    fun senderLabel(lang: AppLanguage) = pick(
        lang,
        en = "Sender / Bank (e.g. bKash, DBBL)",
        bn = "প্রেরক / ব্যাংক (যেমন: bKash, DBBL)",
        hi = "प्रेषक / बैंक",
        de = "Absender / Bank",
        fr = "Expéditeur / Banque",
        it = "Mittente / Banca",
        es = "Remitente / Banco",
        ar = "المرسل / البنك"
    )

    fun autoPairTransfers(lang: AppLanguage) = pick(
        lang,
        en = "Auto-Pair Transfers (Bank ↔ MFS)",
        bn = "অটো ট্রান্সফার পেয়ারিং (Bank ↔ bKash)",
        hi = "ऑटो ट्रांसफर पेयरिंग",
        de = "Umbuchungen automatisch verknüpfen",
        fr = "Appairer les virements",
        it = "Abbina trasferimenti",
        es = "Emparejar transferencias",
        ar = "ربط التحويلات تلقائياً"
    )

    fun autoPairTransfersDesc(lang: AppLanguage) = pick(
        lang,
        en = "Merge matching debit & credit alerts within 10 mins into one transfer",
        bn = "একই সময়ে ব্যাংক থেকে খরচ ও বিকাশে জমা হলে একটি ট্রান্সফার হিসেবে মিলিয়ে নেবে",
        hi = "10 मिनट के भीतर डेबिट-क्रेडिट को एक ट्रांसफर में मिलाएं",
        de = "Passende Buchungen innerhalb von 10 Min. verknüpfen",
        fr = "Fusionner débit et crédit correspondants en 10 min",
        it = "Unisci addebito e accredito entro 10 min",
        es = "Combinar débito y crédito en 10 min",
        ar = "دمج الخصم والإيداع المتطابق خلال 10 دقائق"
    )

    fun separateFeeTracking(lang: AppLanguage) = pick(
        lang,
        en = "Track Fees Separately",
        bn = "চার্জ / ফি আলাদা করে রেকর্ড করুন",
        hi = "शुल्क अलग से ट्रैक करें",
        de = "Gebühren separat erfassen",
        fr = "Suivre les frais séparément",
        it = "Traccia commissioni separatamente",
        es = "Registrar comisiones aparte",
        ar = "تتبع الرسوم بشكل منفصل"
    )

    fun separateFeeTrackingDesc(lang: AppLanguage) = pick(
        lang,
        en = "Log detected MFS/bank charges as a separate expense entry",
        bn = "ক্যাশ-আউট বা ব্যাংক চার্জ থাকলে আলাদা খরচ হিসেবে যোগ করবে",
        hi = "बैंक शुल्क को अलग खर्च के रूप में दर्ज करें",
        de = "Bankgebühren als separate Ausgabe verbuchen",
        fr = "Enregistrer les frais bancaires séparément",
        it = "Registra le spese bancarie separatamente",
        es = "Registrar cargos bancarios como gasto aparte",
        ar = "تسجيل رسوم البنك كمصروف منفصل"
    )

    fun batteryReliabilityTitle(lang: AppLanguage) = pick(
        lang,
        en = "Background Reliability (Battery)",
        bn = "ব্যাকগ্রাউন্ড নির্ভরযোগ্যতা (ব্যাটারি)",
        hi = "बैकग्राउंड विश्वसनीयता (बैटरी)",
        de = "Hintergrund-Zuverlässigkeit (Akku)",
        fr = "Fiabilité en arrière-plan",
        it = "Affidabilità in background",
        es = "Fiabilidad en segundo plano",
        ar = "موثوقية الخلفية (البطارية)"
    )

    fun batteryOptimizedWarning(lang: AppLanguage) = pick(
        lang,
        en = "Battery optimization may delay alerts. Set to Unrestricted for real-time sync.",
        bn = "ফোনের ব্যাটারি সেভার ব্যাকগ্রাউন্ড অ্যালার্ট বন্ধ করতে পারে। 'Unrestricted' করে দিন।",
        hi = "बैटरी बचत अलर्ट में देरी कर सकती है।",
        de = "Akku-Optimierung kann Alarme verzögern.",
        fr = "L'optimisation batterie peut retarder les alertes.",
        it = "L'ottimizzazione batteria può ritardare gli avvisi.",
        es = "El ahorro de batería puede retrasar las alertas.",
        ar = "قد يؤخر توفير البطارية وصول التنبيهات."
    )

    fun batteryUnrestrictedOk(lang: AppLanguage) = pick(
        lang,
        en = "Unrestricted — ready for instant background alerts",
        bn = "অপটিমাইজেশন বন্ধ — রিয়েল-টাইম অ্যালার্টের জন্য প্রস্তুত",
        hi = "अनरिस्ट्रिक्टेड — तुरंत अलर्ट के लिए तैयार",
        de = "Uneingeschränkt — bereit für Sofortbenachrichtigungen",
        fr = "Sans restriction — prêt pour les alertes",
        it = "Senza restrizioni — pronto per avvisi istantanei",
        es = "Sin restricciones — listo para alertas",
        ar = "غير مقيد — جاهز للتنبيهات الفورية"
    )

    fun openBatterySettings(lang: AppLanguage) = pick(
        lang,
        en = "Battery Settings",
        bn = "সেটিংস খুলুন",
        hi = "बैटरी सेटिंग्स",
        de = "Akkueinstellungen",
        fr = "Paramètres batterie",
        it = "Impostazioni batteria",
        es = "Ajustes de batería",
        ar = "إعدادات البطارية"
    )

    fun customBankRules(lang: AppLanguage) = pick(
        lang,
        en = "Custom Bank Sender Rules",
        bn = "কাস্টম ব্যাংক / অ্যাপ রুল",
        hi = "कस्टम बैंक नियम",
        de = "Benutzerdefinierte Bankregeln",
        fr = "Règles bancaires personnalisées",
        it = "Regole banca personalizzate",
        es = "Reglas bancarias personalizadas",
        ar = "قواعد البنوك المخصصة"
    )

    fun customBankRulesHint(lang: AppLanguage) = pick(
        lang,
        en = "Add unlisted bank/app keywords and link them to a specific wallet",
        bn = "অচেনা ব্যাংক বা অ্যাপের নাম/কীওয়ার্ড যোগ করে সরাসরি ওয়ালেটে ম্যাপ করুন",
        hi = "अतिरिक्त बैंक कीवर्ड जोड़ें",
        de = "Stichwörter hinzufügen und mit Konto verknüpfen",
        fr = "Associer des mots-clés à un compte",
        it = "Associa parole chiave a un conto",
        es = "Asocia palabras clave a una cuenta",
        ar = "أضف كلمات مفتاحية لربطها بمحفظة"
    )

    fun addRule(lang: AppLanguage) = pick(
        lang,
        en = "Add Rule",
        bn = "রুল যোগ",
        hi = "नियम जोड़ें",
        de = "Regel hinzufügen",
        fr = "Ajouter une règle",
        it = "Aggiungi regola",
        es = "Añadir regla",
        ar = "إضافة قاعدة"
    )

    fun learnedMerchantsLabel(count: Int, lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "শেখা মার্চেন্ট ক্যাটাগরি: ${CurrencyFormatter.toBengaliDigits(count.toString())}টি"
        AppLanguage.HI -> "सीखे गए व्यापारी नियम: $count"
        AppLanguage.DE -> "Gelernte Händlerregeln: $count"
        AppLanguage.FR -> "Règles marchands apprises : $count"
        AppLanguage.IT -> "Regole esercenti apprese: $count"
        AppLanguage.ES -> "Reglas aprendidas: $count"
        AppLanguage.AR -> "القواعد المتعلَّمة: $count"
        AppLanguage.EN -> "Learned merchant rules: $count"
    }

    fun undo(lang: AppLanguage) = pick(
        lang,
        en = "Undo",
        bn = "পূর্বাবস্থায় ফেরান",
        hi = "पूर्ववत करें",
        de = "Rückgängig",
        fr = "Annuler",
        it = "Annulla",
        es = "Deshacer",
        ar = "تراجع"
    )

    // ---- Phase 3: Premium UI/UX Branding, Navigation, Wallets & Settings ----

    fun tagline(lang: AppLanguage) = pick(
        lang,
        en = "Your Money. Your Family. Your Control.",
        bn = "আপনার অর্থ। আপনার পরিবার। আপনার নিয়ন্ত্রণ।",
        hi = "आपका पैसा। आपका परिवार। आपका नियंत्रण।",
        de = "Dein Geld. Deine Familie. Deine Kontrolle.",
        fr = "Votre argent. Votre famille. Votre contrôle.",
        it = "I tuoi soldi. La tua famiglia. Il tuo controllo.",
        es = "Tu dinero. Tu familia. Tu control.",
        ar = "أموالك. عائلتك. تحكمك."
    )

    fun navHome(lang: AppLanguage) = pick(
        lang,
        en = "Home",
        bn = "হোম",
        hi = "होम",
        de = "Start",
        fr = "Accueil",
        it = "Home",
        es = "Inicio",
        ar = "الرئيسية"
    )

    fun navWallets(lang: AppLanguage) = pick(
        lang,
        en = "Wallets",
        bn = "ওয়ালেট",
        hi = "वॉलेट",
        de = "Konten",
        fr = "Comptes",
        it = "Conti",
        es = "Carteras",
        ar = "المحافظ"
    )

    fun navTransactions(lang: AppLanguage) = pick(
        lang,
        en = "Activity",
        bn = "লেনদেন",
        hi = "गतिविधि",
        de = "Aktivität",
        fr = "Activité",
        it = "Attività",
        es = "Actividad",
        ar = "النشاط"
    )

    fun navReports(lang: AppLanguage) = reports(lang)

    fun navSettings(lang: AppLanguage) = pick(
        lang,
        en = "Settings",
        bn = "সেটিংস",
        hi = "सेटिंग्स",
        de = "Einstellungen",
        fr = "Paramètres",
        it = "Impostazioni",
        es = "Ajustes",
        ar = "الإعدادات"
    )

    fun viewReports(lang: AppLanguage) = reports(lang)

    fun cashBalance(lang: AppLanguage) = pick(
        lang,
        en = "Cash",
        bn = "ক্যাশ",
        hi = "नकद",
        de = "Bargeld",
        fr = "Espèces",
        it = "Contanti",
        es = "Efectivo",
        ar = "نقدي"
    )

    fun bankBalance(lang: AppLanguage) = pick(
        lang,
        en = "Bank",
        bn = "ব্যাংক",
        hi = "बैंक",
        de = "Bank",
        fr = "Banque",
        it = "Banca",
        es = "Banco",
        ar = "بنك"
    )

    fun mfsBalance(lang: AppLanguage) = pick(
        lang,
        en = "MFS",
        bn = "মোবাইল ব্যাংকিং",
        hi = "मोबाइल वॉलेट",
        de = "MFS",
        fr = "Mobile",
        it = "Mobile",
        es = "Móvil",
        ar = "محفظة"
    )

    fun cryptoValuation(lang: AppLanguage) = pick(
        lang,
        en = "Crypto",
        bn = "ক্রিপ্টো",
        hi = "क्रिप्टो",
        de = "Krypto",
        fr = "Crypto",
        it = "Crypto",
        es = "Cripto",
        ar = "كريبتو"
    )

    fun incomeVsExpense(lang: AppLanguage) = pick(
        lang,
        en = "Income vs Expense",
        bn = "আয় বনাম ব্যয়",
        hi = "आय बनाम खर्च",
        de = "Einnahmen vs. Ausgaben",
        fr = "Revenus vs Dépenses",
        it = "Entrate vs Spese",
        es = "Ingresos vs Gastos",
        ar = "الدخل مقابل المصروف"
    )

    fun reviewInbox(lang: AppLanguage) = pick(
        lang,
        en = "Review Inbox",
        bn = "রিভিউ ইনবক্স",
        hi = "रिव्यू इनबॉक्स",
        de = "Posteingang",
        fr = "Boîte de révision",
        it = "Da verificare",
        es = "Bandeja de revisión",
        ar = "صندوق المراجعة"
    )

    fun appearance(lang: AppLanguage) = pick(
        lang,
        en = "Appearance",
        bn = "থিম ও ডিজাইন",
        hi = "दिखावट और थीम",
        de = "Erscheinungsbild",
        fr = "Apparence",
        it = "Aspetto",
        es = "Apariencia",
        ar = "المظهر"
    )

    fun themeSystem(lang: AppLanguage) = pick(
        lang,
        en = "System",
        bn = "সিস্টেম",
        hi = "सिस्टम",
        de = "System",
        fr = "Système",
        it = "Sistema",
        es = "Sistema",
        ar = "النظام"
    )

    fun themeLight(lang: AppLanguage) = pick(
        lang,
        en = "Light",
        bn = "লাইট",
        hi = "लाइट",
        de = "Hell",
        fr = "Clair",
        it = "Chiaro",
        es = "Claro",
        ar = "فاتح"
    )

    fun themeDark(lang: AppLanguage) = pick(
        lang,
        en = "Dark",
        bn = "ডার্ক",
        hi = "डार्क",
        de = "Dunkel",
        fr = "Sombre",
        it = "Scuro",
        es = "Oscuro",
        ar = "داكن"
    )

    fun aboutApp(lang: AppLanguage) = pick(
        lang,
        en = "About My Finance",
        bn = "অ্যাপ সম্পর্কে",
        hi = "ऐप के बारे में",
        de = "Über My Finance",
        fr = "À propos de My Finance",
        it = "Info su My Finance",
        es = "Acerca de My Finance",
        ar = "حول My Finance"
    )
}
