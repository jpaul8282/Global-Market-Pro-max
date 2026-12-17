package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.TransactionRepository
import com.example.ui.AddPayoutDestinationResult
import com.example.ui.GlobalMarketViewModel
import com.example.ui.OwnerPayoutSectionView
import com.example.ui.PayoutDisbursementModal
import com.example.ui.PayoutMethodType
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class ValidatedIbanHistoryTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var db: AppDatabase
    private lateinit var repository: TransactionRepository
    private lateinit var viewModel: GlobalMarketViewModel

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = TransactionRepository(
            transactionDao = db.transactionDao(),
            transactionLogDao = db.transactionLogDao(),
            scannedProductDao = db.scannedProductDao(),
            transactionHistoryDao = db.transactionHistoryDao(),
            salesTerminalDao = db.salesTerminalDao(),
            inventoryProductDao = db.inventoryProductDao(),
            salesTransactionDao = db.salesTransactionDao(),
            payoutWireDao = db.payoutWireDao(),
            validatedBankDestinationDao = db.validatedBankDestinationDao()
        )
        viewModel = GlobalMarketViewModel(repository)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun repository_rejectsInvalidBicAndUpsertsValidatedIbanHistory() = runBlocking {
        val rejected = repository.recordValidatedBankDestination(
            label = "Invalid ING",
            bankName = "ING Bank N.V.",
            accountHolderName = "Jürgen Paul Westerveld",
            iban = "NL43INGB0006372146",
            swiftBic = "INGBLA2XXX"
        )
        assertNull(rejected)
        assertTrue(repository.validatedBankDestinations.first().isEmpty())

        val ing = repository.recordValidatedBankDestination(
            label = "ING Primary",
            bankName = "ING Bank N.V.",
            accountHolderName = "Jürgen Paul Westerveld",
            iban = "nl43 ingb 0006 3721 46",
            swiftBic = "ingbnl2axxx",
            country = "Netherlands",
            currencyCode = "EUR"
        )
        assertNotNull(ing)
        assertEquals("NL43INGB0006372146", ing?.iban)
        assertEquals("INGBNL2AXXX", ing?.swiftBic)
        assertEquals(1, ing?.usageCount)

        val dbDe = repository.recordValidatedBankDestination(
            label = "Frankfurt Ops",
            bankName = "Deutsche Bank AG",
            accountHolderName = "Jane Doe",
            iban = "DE89 3704 0044 0532 0130 00",
            swiftBic = "DEUTDEDDFXX",
            country = "Germany",
            currencyCode = "EUR"
        )
        assertNotNull(dbDe)

        // Recording ING again increments usageCount and promotes it to most recently used
        Thread.sleep(10)
        val ingSecondUse = repository.recordValidatedBankDestination(
            label = "ING Primary",
            bankName = "ING Bank N.V.",
            accountHolderName = "Jürgen Paul Westerveld",
            iban = "NL43INGB0006372146",
            swiftBic = "INGBNL2AXXX",
            country = "Netherlands",
            currencyCode = "EUR"
        )
        assertEquals(2, ingSecondUse?.usageCount)

        val history = repository.validatedBankDestinations.first()
        assertEquals(2, history.size)
        assertEquals("NL43INGB0006372146", history.first().iban)
        assertEquals(2, history.first().usageCount)

        repository.deleteValidatedBankDestination(dbDe!!.id)
        assertEquals(1, repository.validatedBankDestinations.first().size)

        repository.clearValidatedBankDestinations()
        assertTrue(repository.validatedBankDestinations.first().isEmpty())
    }

    @Test
    fun viewModel_recordsValidatedDestinationsAndQuickSelectsHistoryItem() = runBlocking {
        // Applying suggested BIC fix makes ING valid and saves it to local Room history
        viewModel.applySuggestedBicFix("INGBNL2AXXX")

        // Adding another validated bank wire saves it too
        val addRes = viewModel.addBankWireDestination(
            nickname = "Zurich Treasury",
            bankName = "UBS Switzerland AG",
            accountHolderName = "Lukas Meyer",
            accountNumberOrIban = "CH9300762011623852957",
            swiftBic = "UBSWCHZH80A",
            country = "Switzerland",
            currencyCode = "CHF",
            setAsActive = true
        )
        assertTrue(addRes is AddPayoutDestinationResult.Success)
        assertEquals("CH9300762011623852957", viewModel.payoutConfig.value.bankWire.accountNumberOrIban)

        // Wait briefly for Dispatchers.IO writes to land in Room
        val start = System.currentTimeMillis()
        while (repository.validatedBankDestinations.first().size < 2 && System.currentTimeMillis() - start < 3000) {
            Thread.sleep(25)
        }
        val stored = repository.validatedBankDestinations.first()
        assertEquals(2, stored.size)

        // Switch away to PayPal, then quick-select ING from local Room history
        viewModel.selectPayoutMethod(PayoutMethodType.PAYPAL)
        assertEquals(PayoutMethodType.PAYPAL, viewModel.payoutConfig.value.selectedMethod)

        val ingHistoryItem = stored.first { it.iban == "NL43INGB0006372146" }
        viewModel.selectValidatedBankHistoryItem(ingHistoryItem)

        assertEquals(PayoutMethodType.BANK_WIRE, viewModel.payoutConfig.value.selectedMethod)
        assertEquals("NL43INGB0006372146", viewModel.payoutConfig.value.bankWire.accountNumberOrIban)
        assertEquals("INGBNL2AXXX", viewModel.payoutConfig.value.bankWire.swiftBic)
        assertEquals("Jürgen Paul Westerveld", viewModel.payoutConfig.value.bankWire.accountHolderName)
    }

    @Test
    fun payoutDisbursementModal_quickSelectsAndDeletesLocalValidatedHistory() = runBlocking {
        val ing = repository.recordValidatedBankDestination(
            label = "ING Netherlands",
            bankName = "ING Bank N.V.",
            accountHolderName = "Jürgen Paul Westerveld",
            iban = "NL43INGB0006372146",
            swiftBic = "INGBNL2AXXX",
            country = "Netherlands",
            currencyCode = "EUR"
        )!!
        Thread.sleep(10)
        val deBank = repository.recordValidatedBankDestination(
            label = "Deutsche Bank",
            bankName = "Deutsche Bank AG",
            accountHolderName = "Jane Doe",
            iban = "DE89370400440532013000",
            swiftBic = "DEUTDEDDFXX",
            country = "Germany",
            currencyCode = "EUR"
        )!!

        composeTestRule.setContent {
            MyApplicationTheme {
                PayoutDisbursementModal(
                    viewModel = viewModel,
                    onDismiss = {}
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("modal_iban_history_item_${ing.id}")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Quick-select ING Netherlands from local history inside modal
        composeTestRule.onNodeWithTag("modal_iban_history_item_${ing.id}")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("modal_wire_iban_input").assertTextContains("NL43INGB0006372146")
        composeTestRule.onNodeWithTag("modal_wire_bic_input").assertTextContains("INGBNL2AXXX")
        assertEquals("INGBNL2AXXX", viewModel.payoutConfig.value.bankWire.swiftBic)

        // Delete Deutsche Bank entry from local history
        composeTestRule.onNodeWithTag("modal_iban_history_delete_${deBank.id}")
            .performScrollTo()
            .performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("modal_iban_history_item_${deBank.id}")
                .fetchSemanticsNodes().isEmpty()
        }
        assertEquals(1, repository.validatedBankDestinations.first().size)
    }

    @Test
    fun ownerPayoutSection_displaysLocalHistoryEmptyStateThenPopulatesOnSave() {
        composeTestRule.setContent {
            MyApplicationTheme {
                OwnerPayoutSectionView(
                    viewModel = viewModel,
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("owner_payout_section_view")
            .performScrollToNode(hasTestTag("owner_iban_history_empty_state"))
        composeTestRule.onNodeWithTag("owner_iban_history_empty_state")
            .performScrollTo()
            .assertIsDisplayed()

        // Fix the default BIC typo -> automatically saves to Room history and renders item card
        composeTestRule.onNodeWithTag("owner_payout_section_view")
            .performScrollToNode(hasTestTag("owner_wire_fix_bic_button"))
        composeTestRule.onNodeWithTag("owner_wire_fix_bic_button")
            .performScrollTo()
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("owner_iban_history_empty_state")
                .fetchSemanticsNodes().isEmpty()
        }
        composeTestRule.onNodeWithTag("owner_payout_section_view")
            .performScrollToNode(hasTestTag("owner_iban_history_clear_button"))
        composeTestRule.onNodeWithTag("owner_iban_history_clear_button")
            .performScrollTo()
            .assertIsDisplayed()
    }
}
