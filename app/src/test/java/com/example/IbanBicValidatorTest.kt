package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.TransactionRepository
import com.example.ui.GlobalMarketViewModel
import com.example.ui.OwnerPayoutSectionView
import com.example.ui.PayoutDisbursementModal
import com.example.ui.PayoutMethodType
import com.example.ui.theme.MyApplicationTheme
import com.example.util.IbanBicValidator
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class IbanBicValidatorTest {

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
            payoutWireDao = db.payoutWireDao()
        )
        viewModel = GlobalMarketViewModel(repository)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun validateIban_checksIso13616LengthStructureAndMod97Checksum() {
        val valid = IbanBicValidator.validateIban("nl43 ingb 0006 3721 46")
        assertTrue(valid.isValid)
        assertEquals("NL43INGB0006372146", valid.normalizedIban)
        assertEquals("NL", valid.countryCode)
        assertEquals(18, valid.expectedLength)
        assertNull(valid.errorMessage)

        val badChecksum = IbanBicValidator.validateIban("NL44INGB0006372146")
        assertFalse(badChecksum.isValid)
        assertTrue(badChecksum.errorMessage?.contains("MOD-97") == true)

        val badLength = IbanBicValidator.validateIban("NL43INGB000637214")
        assertFalse(badLength.isValid)
        assertTrue(badLength.errorMessage?.contains("18 characters") == true)

        val badBban = IbanBicValidator.validateIban("NL4312340006372146")
        assertFalse(badBban.isValid)
        assertTrue(badBban.errorMessage?.contains("4 bank letters") == true)
    }

    @Test
    fun validateBic_catchesIngbla2xxxTypoAndEnforcesCountryConsistency() {
        val typoBic = IbanBicValidator.validateBic("ingbla2xxx", expectedCountryCode = "NL")
        assertFalse(typoBic.isValid)
        assertEquals("INGBLA2XXX", typoBic.normalizedBic)
        assertEquals("INGBNL2AXXX", typoBic.suggestedFix)
        assertTrue(typoBic.errorMessage?.contains("8 or 11") == true)

        val countryMismatch = IbanBicValidator.validateBic("INGBDE2AXXX", expectedCountryCode = "NL")
        assertFalse(countryMismatch.isValid)
        assertEquals("INGBNL2AXXX", countryMismatch.suggestedFix)
        assertTrue(countryMismatch.errorMessage?.contains("does not match IBAN country 'NL'") == true)

        val valid11 = IbanBicValidator.validateBic("INGBNL2AXXX", expectedCountryCode = "NL")
        assertTrue(valid11.isValid)
        assertNull(valid11.errorMessage)

        val valid8 = IbanBicValidator.validateBic("INGBNL2A", expectedCountryCode = "NL")
        assertTrue(valid8.isValid)
        assertNull(valid8.errorMessage)
    }

    @Test
    fun validateBankWireDetails_flagsDefaultTypoAndPassesAfterFix() {
        val defaultCheck = viewModel.validateBankWireDetails()
        assertFalse(defaultCheck.isValid)
        assertTrue(defaultCheck.ibanResult.isValid)
        assertFalse(defaultCheck.bicResult.isValid)
        assertEquals("INGBNL2AXXX", defaultCheck.bicResult.suggestedFix)

        val validCheck = IbanBicValidator.validateBankWireDetails(
            bankName = "ING Bank N.V.",
            accountHolderName = "Jürgen Paul Westerveld",
            ibanOrAccount = "NL43INGB0006372146",
            swiftBic = "INGBNL2AXXX"
        )
        assertTrue(validCheck.isValid)
        assertNull(validCheck.firstErrorMessage)
    }

    @Test
    fun viewModel_blocksPayoutWithInvalidBicAndAllowsAfterQuickFix() = runBlocking {
        var blockedError: String? = null
        var succeeded = false
        viewModel.disbursePayout(
            method = PayoutMethodType.BANK_WIRE,
            amountInUsd = 150.0,
            currencyCode = "EUR",
            onValidationError = { blockedError = it },
            onSuccess = { succeeded = true }
        )
        assertNotNull(blockedError)
        assertFalse(succeeded)
        assertTrue(repository.allPayoutWireHistory.first().isEmpty())

        var simBlockedError: String? = null
        viewModel.simulateBankWireTransfer(
            amountInUsd = 100.0,
            onValidationError = { simBlockedError = it }
        )
        assertNotNull(simBlockedError)
        assertTrue(repository.allPayoutWireHistory.first().isEmpty())

        // Apply suggested BIC fix and verify payout succeeds
        viewModel.applySuggestedBicFix("INGBNL2AXXX")
        assertEquals("INGBNL2AXXX", viewModel.payoutConfig.value.bankWire.swiftBic)
        assertTrue(viewModel.validateBankWireDetails().isValid)

        var postFixError: String? = null
        viewModel.disbursePayout(
            method = PayoutMethodType.BANK_WIRE,
            amountInUsd = 150.0,
            currencyCode = "EUR",
            onValidationError = { postFixError = it }
        )
        assertNull(postFixError)
        val savedEntity = viewModel.saveDisbursePayout(
            method = PayoutMethodType.BANK_WIRE,
            amountInUsd = 150.0,
            currencyCode = "EUR",
            recipientName = viewModel.payoutConfig.value.bankWire.accountHolderName,
            destinationIdentifier = viewModel.payoutConfig.value.bankWire.accountNumberOrIban
        )
        assertEquals("Payout (Bank Wire Transfer): Jürgen Paul Westerveld", savedEntity.customerName)
        assertTrue(repository.allPayoutWireHistory.first().isNotEmpty())
    }

    @Test
    fun ownerPayoutSection_displaysBicErrorBannerAndQuickFixTransitionsToValid() {
        composeTestRule.setContent {
            MyApplicationTheme {
                OwnerPayoutSectionView(
                    viewModel = viewModel,
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("owner_ing_validation_banner")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("owner_ing_fix_bic_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals("INGBNL2AXXX", viewModel.payoutConfig.value.bankWire.swiftBic)
        composeTestRule.onNodeWithTag("owner_ing_validation_valid_badge")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun payoutDisbursementModal_displaysBicErrorAndQuickFixResolvesIt() {
        composeTestRule.setContent {
            MyApplicationTheme {
                PayoutDisbursementModal(
                    viewModel = viewModel,
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("modal_wire_validation_banner")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("modal_wire_fix_bic_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        assertTrue(
            composeTestRule.onAllNodesWithTag("modal_wire_validation_banner")
                .fetchSemanticsNodes().isEmpty()
        )
    }
}
