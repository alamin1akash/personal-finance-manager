package com.example.util

enum class AppLanguage {
    EN,
    BN
}

object Strings {
    fun appName(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ফাইন্যান্স ম্যানেজার"
        AppLanguage.EN -> "Finance Manager"
    }

    fun dashboard(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ড্যাশবোর্ড"
        AppLanguage.EN -> "Dashboard"
    }

    fun transactions(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "লেনদেন"
        AppLanguage.EN -> "Transactions"
    }

    fun accounts(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "অ্যাকাউন্ট"
        AppLanguage.EN -> "Accounts"
    }

    fun loansAndDebts(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ধার ও ঋণ"
        AppLanguage.EN -> "Loans & Debts"
    }

    fun budgetsAndGoals(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "বাজেট ও লক্ষ্য"
        AppLanguage.EN -> "Budgets & Goals"
    }

    fun reports(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "রিপোর্ট"
        AppLanguage.EN -> "Reports"
    }

    fun totalBalance(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "মোট স্থিতি"
        AppLanguage.EN -> "Total Balance"
    }

    fun thisMonth(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "এই মাস"
        AppLanguage.EN -> "This Month"
    }

    fun totalIncome(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "মোট আয়"
        AppLanguage.EN -> "Total Income"
    }

    fun totalExpense(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "মোট ব্যয়"
        AppLanguage.EN -> "Total Expense"
    }

    fun netSavings(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "নিট সঞ্চয়"
        AppLanguage.EN -> "Net Savings"
    }

    fun addIncome(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "আয় যোগ"
        AppLanguage.EN -> "Add Income"
    }

    fun addExpense(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ব্যয় যোগ"
        AppLanguage.EN -> "Add Expense"
    }

    fun transfer(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ট্রান্সফার"
        AppLanguage.EN -> "Transfer"
    }

    fun addLoan(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ধার যোগ"
        AppLanguage.EN -> "Add Loan"
    }

    fun recentTransactions(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "সাম্প্রতিক লেনদেন"
        AppLanguage.EN -> "Recent Transactions"
    }

    fun viewAll(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "সব দেখুন"
        AppLanguage.EN -> "View All"
    }

    fun noTransactions(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "কোনো লেনদেন পাওয়া যায়নি"
        AppLanguage.EN -> "No transactions found"
    }

    fun all(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "সকল"
        AppLanguage.EN -> "All"
    }

    fun income(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "আয়"
        AppLanguage.EN -> "Income"
    }

    fun expense(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ব্যয়"
        AppLanguage.EN -> "Expense"
    }

    fun searchPlaceholder(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "নোট বা বিবরণ অনুসন্ধান করুন..."
        AppLanguage.EN -> "Search by note or description..."
    }

    fun lentMoney(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "পাওনা (ধার দেওয়া)"
        AppLanguage.EN -> "Money Lent (Receivable)"
    }

    fun borrowedMoney(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "দেনা (ঋণ নেওয়া)"
        AppLanguage.EN -> "Money Borrowed (Payable)"
    }

    fun principal(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "মূল টাকা"
        AppLanguage.EN -> "Principal"
    }

    fun paid(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "পরিশোধ"
        AppLanguage.EN -> "Paid"
    }

    fun remaining(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "বাকি"
        AppLanguage.EN -> "Remaining"
    }

    fun collectPayment(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "টাকা গ্রহণ"
        AppLanguage.EN -> "Collect"
    }

    fun repay(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "পরিশোধ করুন"
        AppLanguage.EN -> "Repay"
    }

    fun settled(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "পরিশোধিত"
        AppLanguage.EN -> "Settled"
    }

    fun active(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "চলমান"
        AppLanguage.EN -> "Active"
    }

    fun budgets(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "মাসিক বাজেট"
        AppLanguage.EN -> "Monthly Budgets"
    }

    fun savingsGoals(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "সঞ্চয় লক্ষ্য"
        AppLanguage.EN -> "Savings Goals"
    }

    fun setBudget(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "বাজেট নির্ধারণ"
        AppLanguage.EN -> "Set Budget"
    }

    fun addGoal(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "নতুন লক্ষ্য যোগ"
        AppLanguage.EN -> "Add Goal"
    }

    fun exportCsv(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "CSV এক্সপোর্ট করুন"
        AppLanguage.EN -> "Export CSV"
    }

    fun categoryBreakdown(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ক্যাটাগরি ভিত্তিক ব্যয়"
        AppLanguage.EN -> "Category Breakdown"
    }

    fun selectAccount(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "অ্যাকাউন্ট নির্বাচন করুন"
        AppLanguage.EN -> "Select Account"
    }

    fun selectCategory(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ক্যাটাগরি নির্বাচন করুন"
        AppLanguage.EN -> "Select Category"
    }

    fun fromAccount(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "উৎস অ্যাকাউন্ট"
        AppLanguage.EN -> "From Account"
    }

    fun toAccount(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "গন্তব্য অ্যাকাউন্ট"
        AppLanguage.EN -> "To Account"
    }

    fun amount(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "টাকার পরিমাণ"
        AppLanguage.EN -> "Amount"
    }

    fun date(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "তারিখ"
        AppLanguage.EN -> "Date"
    }

    fun note(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "নোট (ঐচ্ছিক)"
        AppLanguage.EN -> "Note (Optional)"
    }

    fun personName(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ব্যক্তির নাম"
        AppLanguage.EN -> "Person Name"
    }

    fun phone(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ফোন নম্বর (ঐচ্ছিক)"
        AppLanguage.EN -> "Phone (Optional)"
    }

    fun save(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "সংরক্ষণ করুন"
        AppLanguage.EN -> "Save"
    }

    fun cancel(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "বাতিল"
        AppLanguage.EN -> "Cancel"
    }

    fun delete(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "মুছে ফেলুন"
        AppLanguage.EN -> "Delete"
    }

    fun edit(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "সম্পাদনা"
        AppLanguage.EN -> "Edit"
    }

    fun addAccount(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "নতুন অ্যাকাউন্ট যোগ"
        AppLanguage.EN -> "Add Account"
    }

    fun openingBalance(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "প্রারম্ভিক স্থিতি"
        AppLanguage.EN -> "Opening Balance"
    }

    fun accountName(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "অ্যাকাউন্টের নাম"
        AppLanguage.EN -> "Account Name"
    }

    fun accountType(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "অ্যাকাউন্টের ধরন"
        AppLanguage.EN -> "Account Type"
    }

    fun deposit(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "জমা করুন"
        AppLanguage.EN -> "Deposit"
    }

    fun withdraw(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "উত্তোলন করুন"
        AppLanguage.EN -> "Withdraw"
    }

    fun overBudget(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "বাজেট অতিক্রান্ত!"
        AppLanguage.EN -> "Over Budget!"
    }

    fun targetAmount(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "লক্ষ্যের পরিমাণ"
        AppLanguage.EN -> "Target Amount"
    }

    fun savedAmount(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "সঞ্চিত পরিমাণ"
        AppLanguage.EN -> "Saved Amount"
    }

    fun completed(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "সম্পূর্ণ হয়েছে!"
        AppLanguage.EN -> "Completed!"
    }

    fun language(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ভাষা: বাংলা"
        AppLanguage.EN -> "Language: English"
    }

    fun switchLanguage(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "English এ পরিবর্তন"
        AppLanguage.EN -> "বাংলায় পরিবর্তন"
    }

    fun monthlyOverview(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "মাসিক পরিসংখ্যান"
        AppLanguage.EN -> "Monthly Overview"
    }

    fun availableBalance(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "উপলব্ধ ব্যালেন্স"
        AppLanguage.EN -> "Available Balance"
    }

    fun insufficientBalanceWarning(accountName: String, available: String, requested: String, lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "অপর্যাপ্ত ব্যালেন্স! $accountName-এ উপলব্ধ আছে মাত্র $available, কিন্তু আপনি $requested খরচ বা ট্রান্সফার করার চেষ্টা করেছেন।"
        AppLanguage.EN -> "Insufficient balance! $accountName has only $available available, but you requested $requested."
    }

    fun transferExceedsBalanceWarning(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ট্রান্সফারের পরিমাণ উৎস অ্যাকাউন্টের ব্যালেন্সের চেয়ে বেশি হতে পারে না!"
        AppLanguage.EN -> "Transfer amount cannot exceed source account available balance!"
    }

    fun netWorth(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "নিট সম্পদ (সম্পদ - দায়)"
        AppLanguage.EN -> "Net Worth (Assets - Liabilities)"
    }

    fun totalLiabilities(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "মোট দেনা (দায়)"
        AppLanguage.EN -> "Total Liabilities (Debts)"
    }

    fun totalReceivables(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "মোট পাওনা (প্রাপ্য)"
        AppLanguage.EN -> "Total Receivables (Lent)"
    }

    fun liquidAssets(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "তারল্য নগদ ও ব্যাংক"
        AppLanguage.EN -> "Liquid Money (Cash & Bank)"
    }

    fun loanHistory(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "লেনদেনের ইতিহাস"
        AppLanguage.EN -> "Payment History"
    }

    fun noPaymentHistory(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "এখনো কোনো পরিশোধ বা আদায়ের ইতিহাস নেই"
        AppLanguage.EN -> "No repayment or collection recorded yet"
    }

    fun loanDetails(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ধার/ঋণের বিবরণ"
        AppLanguage.EN -> "Loan Details"
    }

    fun transactionDate(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "লেনদেনের তারিখ (দিন/মাস/বছর)*"
        AppLanguage.EN -> "Transaction Date (DD/MM/YYYY)*"
    }

    fun selectDate(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "তারিখ নির্বাচন করুন"
        AppLanguage.EN -> "Select Date"
    }

    fun invalidDateError(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "লেনদেনের তারিখ আবশ্যক। সঠিক ফরম্যাট (DD/MM/YYYY) নির্বাচন করুন"
        AppLanguage.EN -> "Transaction date is required. Please select or enter valid DD/MM/YYYY"
    }

    fun openingBalanceDate(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "প্রারম্ভিক ব্যালেন্সের তারিখ (দিন/মাস/বছর)*"
        AppLanguage.EN -> "Opening Balance Date (DD/MM/YYYY)*"
    }

    fun accountStatement(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "অ্যাকাউন্ট স্টেটমেন্ট"
        AppLanguage.EN -> "Account Statement"
    }

    fun runningBalance(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "অবশিষ্ট ব্যালেন্স"
        AppLanguage.EN -> "Running Balance"
    }

    fun filterThisMonth(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "চলতি মাস"
        AppLanguage.EN -> "This Month"
    }

    fun filterLastMonth(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "গত মাস"
        AppLanguage.EN -> "Last Month"
    }

    fun filterThisYear(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "চলতি বছর"
        AppLanguage.EN -> "This Year"
    }

    fun filterAllTime(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "সব সময়"
        AppLanguage.EN -> "All Time"
    }

    fun editTransaction(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "লেনদেন সম্পাদনা করুন"
        AppLanguage.EN -> "Edit Transaction"
    }

    fun searchTransactions(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "কীওয়ার্ড, ক্যাটাগরি, নোট বা টাকা দিয়ে খুঁজুন..."
        AppLanguage.EN -> "Search by note, category, account, amount..."
    }

    fun filterChips(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ফিল্টার"
        AppLanguage.EN -> "Filters"
    }

    fun filterByType(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ধরন"
        AppLanguage.EN -> "Type"
    }

    fun filterByCategory(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ক্যাটাগরি"
        AppLanguage.EN -> "Category"
    }

    fun filterByAccount(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "অ্যাকাউন্ট"
        AppLanguage.EN -> "Account"
    }

    fun allCategories(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "সকল ক্যাটাগরি"
        AppLanguage.EN -> "All Categories"
    }

    fun allAccounts(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "সকল অ্যাকাউন্ট"
        AppLanguage.EN -> "All Accounts"
    }

    fun dateRange(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "তারিখ পরিসীমা"
        AppLanguage.EN -> "Date Range"
    }

    fun selectDateRange(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "তারিখ পরিসীমা নির্বাচন করুন"
        AppLanguage.EN -> "Select Date Range"
    }

    fun allTime(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "সব সময়"
        AppLanguage.EN -> "All Time"
    }

    fun today(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "আজ"
        AppLanguage.EN -> "Today"
    }

    fun last30Days(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "গত ৩০ দিন"
        AppLanguage.EN -> "Last 30 Days"
    }

    fun customRange(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "কাস্টম পরিসীমা"
        AppLanguage.EN -> "Custom Range"
    }

    fun startDate(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "শুরুর তারিখ"
        AppLanguage.EN -> "Start Date"
    }

    fun endDate(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "শেষ তারিখ"
        AppLanguage.EN -> "End Date"
    }

    fun apply(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "প্রয়োগ করুন"
        AppLanguage.EN -> "Apply"
    }

    fun clear(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "মুছুন"
        AppLanguage.EN -> "Clear"
    }

    fun clearFilters(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ফিল্টার মুছুন"
        AppLanguage.EN -> "Clear Filters"
    }

    fun noMatchingTransactions(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "কোনো মেলানো লেনদেন পাওয়া যায়নি"
        AppLanguage.EN -> "No matching transactions found"
    }

    fun noMatchingTransactionsHint(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "আপনার অনুসন্ধান, তারিখ পরিসীমা বা ক্যাটাগরি ফিল্টার পরিবর্তন করে দেখুন।"
        AppLanguage.EN -> "Try adjusting your search keyword, date range, or category filters."
    }

    fun invalidDateRange(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "শেষ তারিখ শুরুর তারিখের আগের হতে পারে না"
        AppLanguage.EN -> "End date cannot be earlier than start date"
    }

    fun activeFilters(count: Int, lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "${count}টি ফিল্টার সক্রিয়"
        AppLanguage.EN -> "$count filters active"
    }

    fun invoice(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ইনভয়েস"
        AppLanguage.EN -> "Invoice"
    }

    fun transactionInvoice(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "লেনদেন ইনভয়েস"
        AppLanguage.EN -> "Transaction Invoice"
    }

    fun officialReceipt(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "অফিসিয়াল লেনদেন রসিদ"
        AppLanguage.EN -> "Official Transaction Receipt"
    }

    fun invoiceNumber(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ইনভয়েস নং"
        AppLanguage.EN -> "Invoice No."
    }

    fun downloadInvoice(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ইনভয়েস ডাউনলোড করুন"
        AppLanguage.EN -> "Download Invoice"
    }

    fun downloadPdf(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "পিডিএফ ডাউনলোড (PDF)"
        AppLanguage.EN -> "Download PDF"
    }

    fun downloading(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ডাউনলোড হচ্ছে..."
        AppLanguage.EN -> "Downloading..."
    }

    fun downloadSuccess(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ইনভয়েস ডাউনলোড সম্পন্ন হয়েছে!"
        AppLanguage.EN -> "Invoice downloaded successfully!"
    }

    fun downloadFailed(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ইনভয়েস ডাউনলোড ব্যর্থ হয়েছে"
        AppLanguage.EN -> "Failed to download invoice"
    }

    fun shareInvoice(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "শেয়ার করুন"
        AppLanguage.EN -> "Share Receipt"
    }

    fun paymentMethod(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "পেমেন্ট মাধ্যম"
        AppLanguage.EN -> "Payment Method"
    }

    fun destinationAccount(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "গন্তব্য একাউন্ট"
        AppLanguage.EN -> "Destination Account"
    }

    fun transactionStatus(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "স্ট্যাটাস"
        AppLanguage.EN -> "Status"
    }

    fun statusCompleted(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "সম্পন্ন"
        AppLanguage.EN -> "Completed"
    }

    fun transactionIdLabel(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "লেনদেন আইডি"
        AppLanguage.EN -> "Transaction ID"
    }

    fun issuedDate(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ইস্যুর তারিখ ও সময়"
        AppLanguage.EN -> "Issued Date & Time"
    }

    fun invoiceFooterNotice(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ফাইন্যান্স ম্যানেজার দ্বারা প্রস্তুতকৃত স্বয়ংক্রিয় লেনদেন বিবরণী ও রসিদ।"
        AppLanguage.EN -> "Auto-generated transaction invoice & receipt by Finance Manager."
    }

    fun close(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "বন্ধ করুন"
        AppLanguage.EN -> "Close"
    }

    fun financialSummary(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "আর্থিক বিবরণী"
        AppLanguage.EN -> "Financial Summary"
    }

    fun subtotal(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "মূল পরিমাণ"
        AppLanguage.EN -> "Principal Amount"
    }

    fun processingFee(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "প্রসেসিং ফি"
        AppLanguage.EN -> "Processing Fee"
    }

    fun taxVat(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ভ্যাট / কর (VAT)"
        AppLanguage.EN -> "VAT / Tax"
    }

    fun netSettled(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "মোট পরিশোধিত"
        AppLanguage.EN -> "Net Settled"
    }

    fun freeAmount(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "৳ ০.০০ (ফ্রি)"
        AppLanguage.EN -> "৳ 0.00 (Free)"
    }

    fun taxExempt(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "অব্যাহতিপ্রাপ্ত (0%)"
        AppLanguage.EN -> "Exempt (0%)"
    }

    fun scanToVerify(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "যাচাইকরণ কিউআর ও নিরাপত্তা বারকোড"
        AppLanguage.EN -> "Verification QR & Security Code"
    }

    fun copyInvoiceNumber(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ইনভয়েস নম্বর কপি করুন"
        AppLanguage.EN -> "Copy Invoice Number"
    }

    fun invoiceNumberCopied(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ইনভয়েস নম্বর কপি করা হয়েছে!"
        AppLanguage.EN -> "Invoice number copied to clipboard!"
    }

    fun openPdf(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "পিডিএফ দেখুন"
        AppLanguage.EN -> "View PDF"
    }

    fun digitalReceipt(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ডিজিটাল লেনদেন ভাউচার"
        AppLanguage.EN -> "Digital Transaction Voucher"
    }

    fun biometricSecurity(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "বায়োমেট্রিক নিরাপত্তা"
        AppLanguage.EN -> "Biometric Security"
    }

    fun biometricLock(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ফিঙ্গারপ্রিন্ট ও ফেস লক"
        AppLanguage.EN -> "Fingerprint & Face Lock"
    }

    fun biometricLockDesc(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "আপনার আর্থিক তথ্য সুরক্ষিত রাখতে বায়োমেট্রিক অথেন্টিকেশন ব্যবহার করুন"
        AppLanguage.EN -> "Protect your financial data using biometric authentication"
    }

    fun unlockWithBiometrics(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "বায়োমেট্রিক দিয়ে আনলক করুন"
        AppLanguage.EN -> "Unlock with Biometrics"
    }

    fun appLocked(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "অ্যাপটি লক করা আছে"
        AppLanguage.EN -> "App is Locked"
    }

    fun appLockedSubtitle(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ব্যক্তিগত আর্থিক তথ্য দেখতে আপনার আঙুলের ছাপ বা মুখমণ্ডল স্ক্যান করুন"
        AppLanguage.EN -> "Scan your fingerprint or face to view your personal finance data"
    }

    fun biometricPromptTitle(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ফাইন্যান্স ম্যানেজার আনলক করুন"
        AppLanguage.EN -> "Unlock Finance Manager"
    }

    fun biometricPromptSubtitle(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "আর্থিক তথ্য দেখতে ফিঙ্গারপ্রিন্ট বা ফেস স্ক্যান করুন"
        AppLanguage.EN -> "Scan fingerprint or face to access financial data"
    }

    fun biometricPromptNegative(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "বাতিল করুন"
        AppLanguage.EN -> "Cancel"
    }

    fun biometricAuthSuccess(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "অথেন্টিকেশন সফল হয়েছে"
        AppLanguage.EN -> "Authentication successful"
    }

    fun biometricAuthFailed(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "বায়োমেট্রিক মেলেনি, আবার চেষ্টা করুন"
        AppLanguage.EN -> "Biometric not recognized, try again"
    }

    fun biometricNotAvailable(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "এই ডিভাইসে বায়োমেট্রিক সেন্সর সক্রিয় নেই"
        AppLanguage.EN -> "Biometric sensor is not available on this device"
    }

    fun biometricNotEnrolled(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ডিভাইসের সেটিংসে কোনো ফিঙ্গারপ্রিন্ট বা ফেস রেজিস্টার করা নেই"
        AppLanguage.EN -> "No biometric credentials enrolled in device settings"
    }

    fun biometricEnabledSuccess(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "বায়োমেট্রিক নিরাপত্তা সক্রিয় করা হয়েছে"
        AppLanguage.EN -> "Biometric security enabled"
    }

    fun biometricDisabledSuccess(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "বায়োমেট্রিক নিরাপত্তা বন্ধ করা হয়েছে"
        AppLanguage.EN -> "Biometric security disabled"
    }

    fun lockAppNow(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "অ্যাপ লক করুন"
        AppLanguage.EN -> "Lock App Now"
    }

    fun securitySettings(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "নিরাপত্তা ও বায়োমেট্রিক"
        AppLanguage.EN -> "Security & Biometrics"
    }

    fun testBiometrics(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "বায়োমেট্রিক টেস্ট করুন"
        AppLanguage.EN -> "Test Biometric Prompt"
    }

    fun backupUnlock(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ব্যাকআপ পিন দিয়ে আনলক"
        AppLanguage.EN -> "Unlock with Backup PIN"
    }

    fun sensorStatus(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "বায়োমেট্রিক সেন্সর স্ট্যাটাস"
        AppLanguage.EN -> "Biometric Sensor Status"
    }

    fun sensorReady(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "বায়োমেট্রিক সেন্সর প্রস্তুত (Fingerprint / Face)"
        AppLanguage.EN -> "Biometric Sensor Ready (Fingerprint / Face)"
    }

    fun editWallet(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ওয়ালেট ও ব্যাংক সম্পাদনা"
        AppLanguage.EN -> "Edit Wallet & Bank"
    }

    fun walletStatement(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ওয়ালেট লেনদেন স্টেটমেন্ট"
        AppLanguage.EN -> "Wallet Transaction Statement"
    }

    fun editLoan(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ঋণ / ধার সম্পাদনা"
        AppLanguage.EN -> "Edit Loan / Debt"
    }

    fun loanStatement(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ঋণ ও পরিশোধের স্টেটমেন্ট"
        AppLanguage.EN -> "Loan & Repayment Statement"
    }

    fun monthly(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "মাসিক"
        AppLanguage.EN -> "Monthly"
    }

    fun weekly(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "সাপ্তাহিক"
        AppLanguage.EN -> "Weekly"
    }

    fun yearly(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "বাৎসরিক"
        AppLanguage.EN -> "Yearly"
    }

    fun custom(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "কাস্টম"
        AppLanguage.EN -> "Custom"
    }

    fun exportPdf(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "PDF রিপোর্ট"
        AppLanguage.EN -> "PDF Report"
    }

    fun exportJpg(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "JPG ছবি"
        AppLanguage.EN -> "JPG Image"
    }

    fun exportExcel(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "Excel (CSV)"
        AppLanguage.EN -> "Excel (CSV)"
    }

    fun incomeOnly(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "শুধু আয়"
        AppLanguage.EN -> "Income Only"
    }

    fun expenseOnly(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "শুধু ব্যয়"
        AppLanguage.EN -> "Expense Only"
    }

    fun bothIncomeExpense(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "উভয় (আয় ও ব্যয়)"
        AppLanguage.EN -> "Both (Income & Expense)"
    }

    fun searchReportPlaceholder(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "রিপোর্টে যেকোনো কিছু খুঁজুন (নোট, ক্যাটাগরি, অ্যাকাউন্ট, টাকা)..."
        AppLanguage.EN -> "Search report by note, category, account, amount..."
    }

    fun totalInflow(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "মোট প্রাপ্তি / জমা"
        AppLanguage.EN -> "Total Inflow (Credits)"
    }

    fun totalOutflow(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "মোট খরচ / প্রস্থান"
        AppLanguage.EN -> "Total Outflow (Debits)"
    }

    fun bankName(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ব্যাংক বা অ্যাকাউন্টের নাম"
        AppLanguage.EN -> "Bank or Account Name"
    }

    fun bankNameBn(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "বাংলা নাম (যেমন: ব্র্যাক ব্যাংক, ডিবিবিএল)"
        AppLanguage.EN -> "Bengali Name (e.g. BRAC Bank, DBBL)"
    }

    // ---- Auto-Sync (SMS & Bank Notification Sync) ----

    fun autoSyncTitle(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "অটো-সিংক (ব্যাংক ও এমএফএস)"
        AppLanguage.EN -> "Auto-Sync Hub"
    }

    fun autoSyncSubtitle(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "১০০% অফলাইন • নোটিফিকেশন থেকে সরাসরি ওয়ালেট আপডেট"
        AppLanguage.EN -> "100% offline • Real-time bank & MFS notification sync"
    }

    fun autoSyncActive(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "রিয়েল-টাইম সক্রিয়"
        AppLanguage.EN -> "Live Active"
    }

    fun autoSyncNeedsAccess(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "অনুমতি প্রয়োজন"
        AppLanguage.EN -> "Access Required"
    }

    fun autoSyncPaused(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "বিরত আছে"
        AppLanguage.EN -> "Paused"
    }

    fun enableAutoSync(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "অটো-সিংক চালু করুন"
        AppLanguage.EN -> "Enable Auto-Sync"
    }

    fun enableAutoSyncDesc(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "bKash, Nagad, Rocket ও ব্যাংকের নোটিফিকেশন স্বয়ংক্রিয়ভাবে শনাক্ত করুন"
        AppLanguage.EN -> "Detect bKash, Nagad, Rocket & bank alerts automatically"
    }

    fun autoPostHighConfidence(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "সরাসরি ওয়ালেটে যোগ (Auto-Post)"
        AppLanguage.EN -> "Auto-Post High Confidence"
    }

    fun autoPostHighConfidenceDesc(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "নিশ্চিত মিল (≥৮০%) ও ওয়ালেট ম্যাপ থাকলে অনুমতি ছাড়াই যোগ হবে"
        AppLanguage.EN -> "Automatically post ≥80% confidence matched non-transfer alerts"
    }

    fun instantActionAlerts(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "১-ট্যাপ নোটিফিকেশন অ্যালার্ট"
        AppLanguage.EN -> "1-Tap Action Alerts"
    }

    fun instantActionAlertsDesc(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "নোটিফিকেশন থেকেই সরাসরি 'যোগ করুন' বা 'বাতিল' করুন"
        AppLanguage.EN -> "Approve or ignore detected transactions right from notification shade"
    }

    fun grantNotificationAccess(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "নোটিফিকেশন অ্যাক্সেস দিন"
        AppLanguage.EN -> "Grant Notification Access"
    }

    fun notificationPermissionBtn(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "অ্যালার্ট অনুমতি দিন"
        AppLanguage.EN -> "Allow Instant Alerts"
    }

    fun autoSyncPrivacyNote(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "গোপনীয়তা সুরক্ষিত: কোনো SMS পারমিশন নেই, কোনো ডেটা সার্ভারে যায় না। OTP, PIN ও প্রোমোশনাল মেসেজ স্বয়ংক্রিয়ভাবে বাদ দেওয়া হয়।"
        AppLanguage.EN -> "Privacy First: No SMS permission required, all parsing runs on-device. OTP, PIN & promo alerts are automatically blocked."
    }

    fun pendingQueue(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "অপেক্ষমাণ"
        AppLanguage.EN -> "Pending"
    }

    fun pasteSmsTab(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "SMS পেস্ট / টেস্ট"
        AppLanguage.EN -> "Paste SMS"
    }

    fun settingsAndHistory(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "সেটিংস ও ইতিহাস"
        AppLanguage.EN -> "Settings"
    }

    fun approveAllMatched(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "সব মেলানো যোগ করুন"
        AppLanguage.EN -> "Approve All Matched"
    }

    fun approveAndAdd(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "যোগ করুন"
        AppLanguage.EN -> "Approve"
    }

    fun reconcileAndAdd(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ব্যালেন্স মিলিয়ে যোগ"
        AppLanguage.EN -> "Sync Balance & Add"
    }

    fun dismiss(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "বাদ দিন"
        AppLanguage.EN -> "Dismiss"
    }

    fun clearHistory(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ইতিহাস মুছুন"
        AppLanguage.EN -> "Clear History"
    }

    fun noPendingTransactions(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "কোনো অপেক্ষমাণ ব্যাংক/MFS লেনদেন নেই"
        AppLanguage.EN -> "No pending bank or MFS transactions"
    }

    fun noPendingHint(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "নতুন ব্যাংক বা বিকাশ/নগদ নোটিফিকেশন এলে এখানে দেখা যাবে। অথবা 'SMS পেস্ট' ট্যাব থেকে এখনই টেস্ট করুন।"
        AppLanguage.EN -> "New bank or bKash/Nagad alerts will appear here in real time, or test immediately in the Paste SMS tab."
    }

    fun pendingBannerTitle(count: Int, lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "${CurrencyFormatter.toBengaliDigits(count.toString())}টি নতুন ব্যাংক/MFS লেনদেন পাওয়া গেছে"
        AppLanguage.EN -> "$count pending bank/MFS alert${if (count > 1) "s" else ""} ready"
    }

    fun pendingBannerSubtitle(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "রিভিউ করে ১-ট্যাপে ওয়ালেটে যোগ করতে ট্যাপ করুন"
        AppLanguage.EN -> "Tap to review, match wallets & update balances"
    }

    fun last4DigitsLabel(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "অ্যাকাউন্ট/কার্ডের শেষ ৪ ডিজিট (ঐচ্ছিক)"
        AppLanguage.EN -> "Account/Card Last 4 Digits (Optional)"
    }

    fun senderKeywordsLabel(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "SMS/নোটিফিকেশন কীওয়ার্ড (কমা দিয়ে)"
        AppLanguage.EN -> "SMS/Sender Keywords (comma-separated)"
    }

    fun parseAndQueue(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "বিশ্লেষণ করে অপেক্ষমাণ তালিকায় যোগ"
        AppLanguage.EN -> "Parse & Add to Queue"
    }

    fun bankSmsHint(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "এখানে ব্যাংক বা বিকাশ/নগদের মেসেজ পেস্ট করুন..."
        AppLanguage.EN -> "Paste a bKash, Nagad, or bank SMS/alert here..."
    }

    fun senderLabel(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "প্রেরক / ব্যাংক (যেমন: bKash, DBBL)"
        AppLanguage.EN -> "Sender / Bank (e.g. bKash, DBBL)"
    }

    fun autoPairTransfers(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "অটো ট্রান্সফার পেয়ারিং (Bank ↔ bKash)"
        AppLanguage.EN -> "Auto-Pair Transfers (Bank ↔ MFS)"
    }

    fun autoPairTransfersDesc(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "একই সময়ে ব্যাংক থেকে খরচ ও বিকাশে জমা হলে একটি ট্রান্সফার হিসেবে মিলিয়ে নেবে"
        AppLanguage.EN -> "Merge matching debit & credit alerts within 10 mins into one transfer"
    }

    fun separateFeeTracking(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "চার্জ / ফি আলাদা করে রেকর্ড করুন"
        AppLanguage.EN -> "Track Fees Separately"
    }

    fun separateFeeTrackingDesc(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ক্যাশ-আউট বা ব্যাংক চার্জ থাকলে আলাদা খরচ হিসেবে যোগ করবে"
        AppLanguage.EN -> "Log detected MFS/bank charges as a separate expense entry"
    }

    fun batteryReliabilityTitle(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ব্যাকগ্রাউন্ড নির্ভরযোগ্যতা (ব্যাটারি)"
        AppLanguage.EN -> "Background Reliability (Battery)"
    }

    fun batteryOptimizedWarning(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ফোনের ব্যাটারি সেভার ব্যাকগ্রাউন্ড অ্যালার্ট বন্ধ করতে পারে। 'Unrestricted' করে দিন।"
        AppLanguage.EN -> "Battery optimization may delay alerts. Set to Unrestricted for real-time sync."
    }

    fun batteryUnrestrictedOk(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "অপটিমাইজেশন বন্ধ — রিয়েল-টাইম অ্যালার্টের জন্য প্রস্তুত"
        AppLanguage.EN -> "Unrestricted — ready for instant background alerts"
    }

    fun openBatterySettings(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "সেটিংস খুলুন"
        AppLanguage.EN -> "Battery Settings"
    }

    fun customBankRules(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "কাস্টম ব্যাংক / অ্যাপ রুল"
        AppLanguage.EN -> "Custom Bank Sender Rules"
    }

    fun customBankRulesHint(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "অচেনা ব্যাংক বা অ্যাপের নাম/কীওয়ার্ড যোগ করে সরাসরি ওয়ালেটে ম্যাপ করুন"
        AppLanguage.EN -> "Add unlisted bank/app keywords and link them to a specific wallet"
    }

    fun addRule(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "রুল যোগ"
        AppLanguage.EN -> "Add Rule"
    }

    fun learnedMerchantsLabel(count: Int, lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "শেখা মার্চেন্ট ক্যাটাগরি: ${CurrencyFormatter.toBengaliDigits(count.toString())}টি"
        AppLanguage.EN -> "Learned merchant rules: $count"
    }

    fun undo(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "পূর্বাবস্থায় ফেরান"
        AppLanguage.EN -> "Undo"
    }

    // ---- Phase 3: Premium UI/UX Branding, Navigation, Wallets & Settings ----

    fun tagline(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "আপনার অর্থ। আপনার পরিবার। আপনার নিয়ন্ত্রণ।"
        AppLanguage.EN -> "Your Money. Your Family. Your Control."
    }

    fun navHome(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "হোম"
        AppLanguage.EN -> "Home"
    }

    fun navWallets(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ওয়ালেট"
        AppLanguage.EN -> "Wallets"
    }

    fun navTransactions(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "লেনদেন"
        AppLanguage.EN -> "Activity"
    }

    fun navReports(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "রিপোর্ট"
        AppLanguage.EN -> "Reports"
    }

    fun navSettings(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "সেটিংস"
        AppLanguage.EN -> "Settings"
    }

    fun viewReports(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "রিপোর্ট"
        AppLanguage.EN -> "Reports"
    }

    fun cashBalance(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ক্যাশ"
        AppLanguage.EN -> "Cash"
    }

    fun bankBalance(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ব্যাংক"
        AppLanguage.EN -> "Bank"
    }

    fun mfsBalance(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "মোবাইল ব্যাংকিং"
        AppLanguage.EN -> "MFS"
    }

    fun cryptoValuation(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ক্রিপ্টো"
        AppLanguage.EN -> "Crypto"
    }

    fun incomeVsExpense(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "আয় বনাম ব্যয়"
        AppLanguage.EN -> "Income vs Expense"
    }

    fun reviewInbox(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "রিভিউ ইনবক্স"
        AppLanguage.EN -> "Review Inbox"
    }

    fun appearance(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "থিম ও ডিজাইন"
        AppLanguage.EN -> "Appearance"
    }

    fun themeSystem(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "সিস্টেম"
        AppLanguage.EN -> "System"
    }

    fun themeLight(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "লাইট"
        AppLanguage.EN -> "Light"
    }

    fun themeDark(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "ডার্ক"
        AppLanguage.EN -> "Dark"
    }

    fun aboutApp(lang: AppLanguage) = when (lang) {
        AppLanguage.BN -> "অ্যাপ সম্পর্কে"
        AppLanguage.EN -> "About Finance Manager"
    }
}



