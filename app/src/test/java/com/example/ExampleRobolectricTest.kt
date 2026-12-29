package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.dao.FinanceDao
import com.example.data.database.AppDatabase
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.Category
import com.example.data.model.CategoryType
import com.example.data.model.Loan
import com.example.data.model.LoanStatus
import com.example.data.model.LoanType
import com.example.data.model.Transaction
import com.example.data.model.TransactionDetail
import com.example.data.model.TransactionType
import com.example.data.repository.FinanceRepository
import com.example.data.repository.TransactionOperationResult
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter
import com.example.util.InvoiceHelper
import com.example.util.Strings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: FinanceDao
    private lateinit var repository: FinanceRepository

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.financeDao()
        repository = FinanceRepository(dao)

        runBlocking {
            AppDatabase.prepopulateDatabase(dao)
        }
    }

    @After
    @Throws(IOException::class)
    fun closeDb() {
        db.close()
    }

    @Test
    fun `test app name and context launch`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Finance Manager", appName)
    }

    @Test
    fun `test loan and debt management test cases A through E with net worth tracking`() = runBlocking {
        val accounts = repository.allAccounts.first()
        val initialCash = accounts.first { it.type == AccountType.CASH }
        val initialBank = accounts.first { it.type == AccountType.BANK }

        // [TEST CASE A]: Start with Bank ৳10,000 and Cash ৳0
        repository.updateAccount(initialBank.copy(initialBalance = 10000.0))
        repository.updateAccount(initialCash.copy(initialBalance = 0.0))

        val cashId = initialCash.id
        val bankId = initialBank.id

        var cashBalance = repository.calculateAccountBalance(cashId)
        var bankBalance = repository.calculateAccountBalance(bankId)
        var totalLiquid = cashBalance + bankBalance
        var liabilities = 0.0
        var receivables = 0.0
        var netWorth = totalLiquid + receivables - liabilities

        assertEquals(0.0, cashBalance, 0.001)
        assertEquals(10000.0, bankBalance, 0.001)
        assertEquals(10000.0, totalLiquid, 0.001)
        assertEquals(0.0, liabilities, 0.001)
        assertEquals(0.0, receivables, 0.001)
        assertEquals(10000.0, netWorth, 0.001)

        // [TEST CASE B]: Borrow ৳5,000 into Cash: Cash ৳5,000, total liquid money ৳15,000, liability ৳5,000, net worth ৳10,000
        val testLoanDate = System.currentTimeMillis()
        val borrowResult = repository.recordLoanCreation(
            personName = "Lender Rahim",
            phone = "01711111111",
            type = LoanType.BORROWED,
            principalAmount = 5000.0,
            accountId = cashId,
            date = testLoanDate,
            dueDate = null,
            note = "Emergency loan"
        )
        assertTrue(borrowResult is TransactionOperationResult.Success)
        val borrowedLoanId = (borrowResult as TransactionOperationResult.Success).id

        val borrowedLoan = dao.getLoanById(borrowedLoanId)
        assertNotNull(borrowedLoan)

        cashBalance = repository.calculateAccountBalance(cashId)
        bankBalance = repository.calculateAccountBalance(bankId)
        totalLiquid = cashBalance + bankBalance
        liabilities = borrowedLoan!!.remainingAmount
        receivables = 0.0
        netWorth = totalLiquid + receivables - liabilities

        assertEquals(5000.0, cashBalance, 0.001)
        assertEquals(10000.0, bankBalance, 0.001)
        assertEquals(15000.0, totalLiquid, 0.001)
        assertEquals(5000.0, liabilities, 0.001)
        assertEquals(10000.0, netWorth, 0.001)

        // [TEST CASE C]: Repay ৳2,000 from Cash: Cash ৳3,000, liability ৳3,000, net worth ৳10,000
        val repayResult = repository.recordLoanPayment(
            loan = borrowedLoan,
            paymentAmount = 2000.0,
            accountId = cashId,
            date = System.currentTimeMillis(),
            note = "Partial repayment"
        )
        assertTrue(repayResult is TransactionOperationResult.Success)

        val updatedBorrowedLoan = dao.getLoanById(borrowedLoanId)!!
        assertEquals(2000.0, updatedBorrowedLoan.paidAmount, 0.001)
        assertEquals(3000.0, updatedBorrowedLoan.remainingAmount, 0.001)

        cashBalance = repository.calculateAccountBalance(cashId)
        bankBalance = repository.calculateAccountBalance(bankId)
        totalLiquid = cashBalance + bankBalance
        liabilities = updatedBorrowedLoan.remainingAmount
        netWorth = totalLiquid + receivables - liabilities

        assertEquals(3000.0, cashBalance, 0.001)
        assertEquals(10000.0, bankBalance, 0.001)
        assertEquals(13000.0, totalLiquid, 0.001)
        assertEquals(3000.0, liabilities, 0.001)
        assertEquals(10000.0, netWorth, 0.001)

        // [TEST CASE D]: Lend ৳1,000 from Cash to another person: Cash ৳2,000, receivable ৳1,000, liability ৳3,000, net worth ৳10,000
        val lendResult = repository.recordLoanCreation(
            personName = "Borrower Karim",
            phone = "01822222222",
            type = LoanType.LENT,
            principalAmount = 1000.0,
            accountId = cashId,
            date = testLoanDate,
            dueDate = null,
            note = "Lent for hospital bill"
        )
        assertTrue(lendResult is TransactionOperationResult.Success)
        val lentLoanId = (lendResult as TransactionOperationResult.Success).id

        val lentLoan = dao.getLoanById(lentLoanId)!!
        assertEquals(1000.0, lentLoan.principalAmount, 0.001)
        assertEquals(1000.0, lentLoan.remainingAmount, 0.001)

        cashBalance = repository.calculateAccountBalance(cashId)
        bankBalance = repository.calculateAccountBalance(bankId)
        totalLiquid = cashBalance + bankBalance
        receivables = lentLoan.remainingAmount
        liabilities = updatedBorrowedLoan.remainingAmount
        netWorth = totalLiquid + receivables - liabilities

        assertEquals(2000.0, cashBalance, 0.001)
        assertEquals(10000.0, bankBalance, 0.001)
        assertEquals(12000.0, totalLiquid, 0.001)
        assertEquals(1000.0, receivables, 0.001)
        assertEquals(3000.0, liabilities, 0.001)
        assertEquals(10000.0, netWorth, 0.001)

        // [TEST CASE E]: Collect ৳400 from Borrower Karim into Cash: Cash ৳2,400, receivable ৳600, liability ৳3,000, net worth ৳10,000
        val collectResult = repository.recordLoanPayment(
            loan = lentLoan,
            paymentAmount = 400.0,
            accountId = cashId,
            date = System.currentTimeMillis(),
            note = "Karim returned 400"
        )
        assertTrue(collectResult is TransactionOperationResult.Success)

        val updatedLentLoan = dao.getLoanById(lentLoanId)!!
        assertEquals(400.0, updatedLentLoan.paidAmount, 0.001)
        assertEquals(600.0, updatedLentLoan.remainingAmount, 0.001)

        cashBalance = repository.calculateAccountBalance(cashId)
        bankBalance = repository.calculateAccountBalance(bankId)
        totalLiquid = cashBalance + bankBalance
        receivables = updatedLentLoan.remainingAmount
        liabilities = updatedBorrowedLoan.remainingAmount
        netWorth = totalLiquid + receivables - liabilities

        assertEquals(2400.0, cashBalance, 0.001)
        assertEquals(10000.0, bankBalance, 0.001)
        assertEquals(12400.0, totalLiquid, 0.001)
        assertEquals(600.0, receivables, 0.001)
        assertEquals(3000.0, liabilities, 0.001)
        assertEquals(10000.0, netWorth, 0.001)

        // Verify that Payments / Collections history is persisted
        val payments = dao.getPaymentsForLoan(lentLoanId).first()
        assertEquals(1, payments.size)
        assertEquals(400.0, payments[0].amount, 0.001)
        assertEquals(cashId, payments[0].accountId)

        // Verify Validation Edge Cases:
        // 1. Reject collecting more than remaining principal (attempting to collect ৳700 when remaining is ৳600)
        val excessiveCollect = repository.recordLoanPayment(
            loan = updatedLentLoan,
            paymentAmount = 700.0,
            accountId = cashId,
            date = System.currentTimeMillis(),
            note = "Excessive collection"
        )
        assertTrue("Collecting more than remaining principal must be rejected", excessiveCollect is TransactionOperationResult.Error)

        // 2. Reject repaying more than remaining principal (attempting to repay ৳4,000 when remaining is ৳3,000)
        val excessiveRepay = repository.recordLoanPayment(
            loan = updatedBorrowedLoan,
            paymentAmount = 4000.0,
            accountId = cashId,
            date = System.currentTimeMillis(),
            note = "Excessive repayment"
        )
        assertTrue("Repaying more than remaining principal must be rejected", excessiveRepay is TransactionOperationResult.Error)

        // 3. Reject repaying if account has insufficient funds (attempting to repay ৳3,000 from Cash when Cash only has ৳2,400)
        val insufficientRepay = repository.recordLoanPayment(
            loan = updatedBorrowedLoan,
            paymentAmount = 3000.0,
            accountId = cashId,
            date = System.currentTimeMillis(),
            note = "Repay exceeding cash balance"
        )
        assertTrue("Repayment exceeding account balance must be rejected", insufficientRepay is TransactionOperationResult.InsufficientFunds)

        // 4. Reject lending more than available balance (attempting to lend ৳5,000 from Cash when Cash only has ৳2,400)
        val excessiveLend = repository.recordLoanCreation(
            personName = "Borrower Jamal",
            phone = "",
            type = LoanType.LENT,
            principalAmount = 5000.0,
            accountId = cashId,
            date = System.currentTimeMillis(),
            dueDate = null,
            note = "Exceeding cash"
        )
        assertTrue("Lending more than available balance must be rejected", excessiveLend is TransactionOperationResult.InsufficientFunds)
    }

    @Test
    fun `test strict account balance rules and transfer tests`() = runBlocking {
        val accounts = repository.allAccounts.first()
        val initialCash = accounts.first { it.type == AccountType.CASH }
        val initialBank = accounts.first { it.type == AccountType.BANK }

        repository.updateAccount(initialBank.copy(initialBalance = 20000.0))
        repository.updateAccount(initialCash.copy(initialBalance = 0.0))

        val cashId = initialCash.id
        val bankId = initialBank.id

        val foodCat = repository.allCategories.first().first { it.type == CategoryType.EXPENSE }

        // Attempting a ৳2,000 Cash expense must be blocked
        val resultB = repository.recordExpense(
            amount = 2000.0,
            accountId = cashId,
            categoryId = foodCat.id,
            date = System.currentTimeMillis(),
            note = "Attempt expense"
        )
        assertTrue(resultB is TransactionOperationResult.InsufficientFunds)

        // Transfer ৳5,000 from Bank to Cash
        val resultC = repository.executeTransfer(
            fromAccountId = bankId,
            toAccountId = cashId,
            amount = 5000.0,
            date = System.currentTimeMillis(),
            note = "ATM withdrawal"
        )
        assertTrue(resultC is TransactionOperationResult.Success)
        assertEquals(15000.0, repository.calculateAccountBalance(bankId), 0.001)
        assertEquals(5000.0, repository.calculateAccountBalance(cashId), 0.001)

        // Spend ৳2,000 from Cash
        val resultD = repository.recordExpense(
            amount = 2000.0,
            accountId = cashId,
            categoryId = foodCat.id,
            date = System.currentTimeMillis(),
            note = "Groceries"
        )
        assertTrue(resultD is TransactionOperationResult.Success)
        assertEquals(15000.0, repository.calculateAccountBalance(bankId), 0.001)
        assertEquals(3000.0, repository.calculateAccountBalance(cashId), 0.001)
    }

    @Test
    fun `test mandatory transaction date across all transaction types`() = runBlocking {
        val accounts = repository.allAccounts.first()
        val bank = accounts.first { it.type == AccountType.BANK }
        val cash = accounts.first { it.type == AccountType.CASH }
        val salaryCat = repository.allCategories.first().first { it.type == CategoryType.INCOME }
        val foodCat = repository.allCategories.first().first { it.type == CategoryType.EXPENSE }

        // Setup base balances
        repository.updateAccount(bank.copy(initialBalance = 20000.0))
        repository.updateAccount(cash.copy(initialBalance = 5000.0))

        val date1 = 1776510000000L // e.g. 18/04/2026
        val date2 = 1776596400000L // e.g. 19/04/2026
        val date3 = 1776682800000L // e.g. 20/04/2026

        // 1. Income with mandatory date
        val incomeResult = repository.recordIncome(
            amount = 15000.0,
            accountId = bank.id,
            categoryId = salaryCat.id,
            date = date1,
            note = "April Salary"
        )
        assertTrue(incomeResult is TransactionOperationResult.Success)
        val incomeTxId = (incomeResult as TransactionOperationResult.Success).id
        val fetchedIncome = dao.getTransactionById(incomeTxId)!!
        assertEquals(date1, fetchedIncome.date)
        assertEquals(TransactionType.INCOME, fetchedIncome.type)

        // 2. Expense with mandatory date
        val expenseResult = repository.recordExpense(
            amount = 1200.0,
            accountId = cash.id,
            categoryId = foodCat.id,
            date = date2,
            note = "Dinner groceries"
        )
        assertTrue(expenseResult is TransactionOperationResult.Success)
        val expenseTxId = (expenseResult as TransactionOperationResult.Success).id
        val fetchedExpense = dao.getTransactionById(expenseTxId)!!
        assertEquals(date2, fetchedExpense.date)
        assertEquals(TransactionType.EXPENSE, fetchedExpense.type)

        // 3. Transfer with mandatory date & consistency across source and destination
        val transferResult = repository.executeTransfer(
            fromAccountId = bank.id,
            toAccountId = cash.id,
            amount = 3000.0,
            date = date3,
            note = "Branch withdrawal"
        )
        assertTrue(transferResult is TransactionOperationResult.Success)
        val transferTxId = (transferResult as TransactionOperationResult.Success).id
        val fetchedTransfer = dao.getTransactionById(transferTxId)!!
        assertEquals(date3, fetchedTransfer.date)
        assertEquals(bank.id, fetchedTransfer.accountId)
        assertEquals(cash.id, fetchedTransfer.toAccountId)

        // Verify account transactions queries return consistent dates
        val bankTxs = dao.getTransactionsForAccount(bank.id).first()
        val cashTxs = dao.getTransactionsForAccount(cash.id).first()
        assertTrue(bankTxs.any { it.id == transferTxId && it.date == date3 })
        assertTrue(cashTxs.any { it.id == transferTxId && it.date == date3 })

        // 4. Money borrowed with mandatory date
        val borrowDate = date1
        val borrowRes = repository.recordLoanCreation(
            personName = "Uncle Hasan",
            phone = "01733333333",
            type = LoanType.BORROWED,
            principalAmount = 8000.0,
            accountId = cash.id,
            date = borrowDate,
            dueDate = null,
            note = "Home repair"
        )
        assertTrue(borrowRes is TransactionOperationResult.Success)
        val borrowLoanId = (borrowRes as TransactionOperationResult.Success).id
        val fetchedBorrowLoan = dao.getLoanById(borrowLoanId)!!
        assertEquals(borrowDate, fetchedBorrowLoan.date)

        // 5. Money lent with mandatory date
        val lendDate = date2
        val lendRes = repository.recordLoanCreation(
            personName = "Cousin Sohel",
            phone = "01744444444",
            type = LoanType.LENT,
            principalAmount = 2000.0,
            accountId = cash.id,
            date = lendDate,
            dueDate = null,
            note = "Shop advance"
        )
        assertTrue(lendRes is TransactionOperationResult.Success)
        val lendLoanId = (lendRes as TransactionOperationResult.Success).id
        val fetchedLendLoan = dao.getLoanById(lendLoanId)!!
        assertEquals(lendDate, fetchedLendLoan.date)

        // 6. Loan repayment with mandatory date
        val repayDate = date3
        val repayRes = repository.recordLoanPayment(
            loan = fetchedBorrowLoan,
            paymentAmount = 4000.0,
            accountId = cash.id,
            date = repayDate,
            note = "Partial repayment installment 1"
        )
        assertTrue(repayRes is TransactionOperationResult.Success)
        val borrowPayments = dao.getPaymentsForLoan(borrowLoanId).first()
        assertEquals(1, borrowPayments.size)
        assertEquals(repayDate, borrowPayments[0].date)

        // 7. Loan collection with mandatory date
        val collectDate = date3
        val collectRes = repository.recordLoanPayment(
            loan = fetchedLendLoan,
            paymentAmount = 1000.0,
            accountId = cash.id,
            date = collectDate,
            note = "Sohel return half"
        )
        assertTrue(collectRes is TransactionOperationResult.Success)
        val lendPayments = dao.getPaymentsForLoan(lendLoanId).first()
        assertEquals(1, lendPayments.size)
        assertEquals(collectDate, lendPayments[0].date)

        // 8. Opening balance adjustment with mandatory date
        val openingDate = 1776000000000L
        repository.updateAccount(cash.copy(initialBalance = 10000.0, openingBalanceDate = openingDate))
        val updatedCashAcc = dao.getAccountById(cash.id)!!
        assertEquals(10000.0, updatedCashAcc.initialBalance, 0.001)
        assertEquals(openingDate, updatedCashAcc.openingBalanceDate)

        // 9. Rejection of invalid/missing date (<= 0)
        val invalidDateTx = Transaction(
            type = TransactionType.EXPENSE,
            amount = 500.0,
            accountId = cash.id,
            date = 0L,
            note = "No date"
        )
        val updateResult = repository.updateTransactionWithValidation(invalidDateTx)
        assertTrue("Transactions with date <= 0 must be rejected", updateResult is TransactionOperationResult.Error)

        val invalidLoanRes = repository.recordLoanCreation(
            personName = "Nobody",
            phone = "",
            type = LoanType.BORROWED,
            principalAmount = 100.0,
            accountId = cash.id,
            date = 0L,
            note = ""
        )
        assertTrue("Loans with date <= 0 must be rejected", invalidLoanRes is TransactionOperationResult.Error)

        val invalidPaymentRes = repository.recordLoanPayment(
            loan = fetchedBorrowLoan,
            paymentAmount = 50.0,
            accountId = cash.id,
            date = -1L,
            note = ""
        )
        assertTrue("Payments with date <= 0 must be rejected", invalidPaymentRes is TransactionOperationResult.Error)

        // 10. Verify sorting: Newest transaction date first (ORDER BY date DESC, id DESC)
        val allTxs = dao.getAllTransactions().first()
        for (i in 0 until allTxs.size - 1) {
            val curr = allTxs[i]
            val next = allTxs[i + 1]
            assertTrue(
                "Transactions must be sorted by date DESC, id DESC: curr.date=${curr.date}, next.date=${next.date}",
                curr.date > next.date || (curr.date == next.date && curr.id >= next.id)
            )
        }
    }

    @Test
    fun `test transaction history search and multi-criteria filtering by keyword, date range, and specific category`() = runBlocking {
        val accounts = repository.allAccounts.first()
        val cash = accounts.first { it.type == AccountType.CASH }
        val bank = accounts.first { it.type == AccountType.BANK }

        val categories = repository.allCategories.first()
        val foodCat = categories.first { it.name.contains("Food", ignoreCase = true) }
        val salaryCat = categories.first { it.name.contains("Salary", ignoreCase = true) }
        val shoppingCat = categories.first { it.name.contains("Shopping", ignoreCase = true) }

        val dayMillis = 24L * 60 * 60 * 1000
        val baseDate = 1776000000000L // arbitrary fixed date

        // Seed initial balance in Cash & Bank
        repository.updateAccount(cash.copy(initialBalance = 20000.0))
        repository.updateAccount(bank.copy(initialBalance = 50000.0))

        // Create 4 distinct transactions:
        // Tx1: Expense, Food, "Delicious Biryani dinner", 750 BDT, Cash, baseDate - 2 days
        val tx1Id = repository.insertTransaction(
            Transaction(
                type = TransactionType.EXPENSE,
                amount = 750.0,
                accountId = cash.id,
                categoryId = foodCat.id,
                date = baseDate - (2 * dayMillis),
                note = "Delicious Biryani dinner"
            )
        )
        assertTrue(tx1Id > 0)

        // Tx2: Income, Salary, "October Tech Salary", 50000 BDT, Bank, baseDate - 1 day
        val tx2Id = repository.insertTransaction(
            Transaction(
                type = TransactionType.INCOME,
                amount = 50000.0,
                accountId = bank.id,
                categoryId = salaryCat.id,
                date = baseDate - dayMillis,
                note = "October Tech Salary"
            )
        )
        assertTrue(tx2Id > 0)

        // Tx3: Expense, Shopping, "Eid clothes shopping", 3200 BDT, Cash, baseDate
        val tx3Id = repository.insertTransaction(
            Transaction(
                type = TransactionType.EXPENSE,
                amount = 3200.0,
                accountId = cash.id,
                categoryId = shoppingCat.id,
                date = baseDate,
                note = "Eid clothes shopping"
            )
        )
        assertTrue(tx3Id > 0)

        // Tx4: Transfer, Cash to Bank, "Atm deposit", 5000 BDT, baseDate
        val tx4Res = repository.executeTransfer(
            fromAccountId = cash.id,
            toAccountId = bank.id,
            amount = 5000.0,
            date = baseDate,
            note = "Atm deposit"
        )
        assertTrue(tx4Res is TransactionOperationResult.Success)

        val allAccountsList = dao.getAllAccounts().first()
        val allCategoriesList = dao.getAllCategories().first()
        val accMap = allAccountsList.associateBy { it.id }
        val catMap = allCategoriesList.associateBy { it.id }
        val allDetails: List<TransactionDetail> = dao.getAllTransactions().first().map { tx ->
            TransactionDetail(
                transaction = tx,
                account = accMap[tx.accountId],
                toAccount = tx.toAccountId?.let { accMap[it] },
                category = tx.categoryId?.let { catMap[it] }
            )
        }
        assertTrue("Should have at least 4 transactions", allDetails.size >= 4)

        // 1. Keyword search tests:
        // a) Search by note "Biryani"
        val biryaniResults = allDetails.filter { detail ->
            detail.transaction.note.contains("Biryani", ignoreCase = true)
        }
        assertEquals(1, biryaniResults.size)
        assertEquals(750.0, biryaniResults[0].transaction.amount, 0.001)

        // b) Search by category Bengali name "খাবার"
        val foodResults = allDetails.filter { detail ->
            detail.category?.nameBn?.contains("খাবার") == true
        }
        assertEquals(1, foodResults.size)
        assertEquals(foodCat.id, foodResults[0].transaction.categoryId)

        // c) Search by amount "50000"
        val salaryResults = allDetails.filter { detail ->
            detail.transaction.amount.toLong().toString() == "50000"
        }
        assertEquals(1, salaryResults.size)
        assertEquals(TransactionType.INCOME, salaryResults[0].transaction.type)

        // 2. Specific Category filter tests:
        // Filter by Shopping category
        val shoppingResults = allDetails.filter { it.transaction.categoryId == shoppingCat.id }
        assertEquals(1, shoppingResults.size)
        assertEquals(3200.0, shoppingResults[0].transaction.amount, 0.001)

        // 3. Type filter tests:
        val incomeOnly = allDetails.filter { it.transaction.type == TransactionType.INCOME }
        assertEquals(1, incomeOnly.size)
        assertEquals(salaryCat.id, incomeOnly[0].transaction.categoryId)

        val transfersOnly = allDetails.filter { it.transaction.type == TransactionType.TRANSFER }
        assertEquals(1, transfersOnly.size)
        assertEquals("Atm deposit", transfersOnly[0].transaction.note)

        // 4. Date Range filter tests:
        // Filter for range [baseDate - 1 day, baseDate]
        val rangeStart = baseDate - dayMillis
        val rangeEnd = baseDate + 1000L
        val dateRangeResults = allDetails.filter {
            it.transaction.date in rangeStart..rangeEnd
        }
        // Should contain Tx2, Tx3, and Tx4, but NOT Tx1 (which is baseDate - 2 days)
        assertEquals(3, dateRangeResults.size)
        assertTrue(dateRangeResults.none { it.transaction.amount == 750.0 })

        // 5. Preserved sorting verification:
        for (i in 0 until allDetails.size - 1) {
            val curr = allDetails[i].transaction
            val next = allDetails[i + 1].transaction
            assertTrue(
                "Must be sorted date DESC, id DESC",
                curr.date > next.date || (curr.date == next.date && curr.id >= next.id)
            )
        }
    }

    @Test
    fun testTransactionInvoiceAndDownloadFlow() = runBlocking {
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        val accounts = dao.getAllAccounts().first()
        val categories = dao.getAllCategories().first()
        val account = accounts.first()
        val category = categories.first { it.type == CategoryType.EXPENSE }

        // Create an expense transaction for an invoice test
        val txId = repository.insertTransaction(
            Transaction(
                type = TransactionType.EXPENSE,
                amount = 2500.0,
                categoryId = category.id,
                accountId = account.id,
                date = System.currentTimeMillis(),
                note = "Monthly Grocery Purchase"
            )
        )
        assertTrue(txId > 0)

        val tx = dao.getTransactionById(txId)
        assertNotNull(tx)

        val detail = TransactionDetail(
            transaction = tx!!,
            category = category,
            account = account
        )

        // 1. Verify Invoice Numbering
        val invNumber = InvoiceHelper.getInvoiceNumber(detail)
        assertTrue("Invoice number should start with INV-", invNumber.startsWith("INV-"))
        assertTrue("Invoice number should contain transaction ID", invNumber.contains(String.format("%04d", txId)))

        // 2. Verify Invoice Localized Strings
        assertEquals("ইনভয়েস", Strings.invoice(AppLanguage.BN))
        assertEquals("Invoice", Strings.invoice(AppLanguage.EN))
        assertEquals("ইনভয়েস ডাউনলোড করুন", Strings.downloadInvoice(AppLanguage.BN))
        assertEquals("Download Invoice", Strings.downloadInvoice(AppLanguage.EN))
        assertEquals("সম্পন্ন", Strings.statusCompleted(AppLanguage.BN))
        assertEquals("Completed", Strings.statusCompleted(AppLanguage.EN))

        // 3. Verify Invoice Generation & Download
        val downloadResult = InvoiceHelper.downloadInvoice(appContext, detail, isBengali = true)
        assertTrue("Invoice download should succeed: ${downloadResult.message}", downloadResult.success)
        assertTrue("File name should be ${invNumber}.pdf", downloadResult.fileName == "${invNumber}.pdf")
        assertNotNull("Generated file or target should not be null", downloadResult.file)
        if (downloadResult.file != null && downloadResult.file.exists()) {
            assertTrue("PDF file size should be greater than 0", downloadResult.file.length() > 0)
        }
    }
}
