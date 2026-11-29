package com.pasajeya.app.demo

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.pasajeya.app.core.theme.PasajeYaTheme
import com.pasajeya.app.feature.auth.domain.AccountRepository
import com.pasajeya.app.feature.auth.domain.AuthRepository
import com.pasajeya.app.feature.auth.domain.BenefitType
import com.pasajeya.app.feature.auth.domain.CommonPasswordsProvider
import com.pasajeya.app.feature.auth.domain.DeviceSessionRepository
import com.pasajeya.app.feature.auth.domain.DocumentTextRecognizer
import com.pasajeya.app.feature.auth.domain.RegistrationRepository
import com.pasajeya.app.feature.auth.domain.model.AuthUser
import com.pasajeya.app.feature.auth.domain.model.RouteOption
import com.pasajeya.app.feature.auth.domain.model.UserRole
import com.pasajeya.app.feature.auth.ui.common.SessionActionsViewModel
import com.pasajeya.app.feature.auth.ui.login.LoginScreen
import com.pasajeya.app.feature.auth.ui.login.LoginViewModel
import com.pasajeya.app.feature.auth.ui.register.RegisterScreen
import com.pasajeya.app.feature.auth.ui.register.RegisterViewModel
import com.pasajeya.app.feature.auth.ui.role.RoleSelectionScreen
import com.pasajeya.app.feature.auth.ui.verification.VerificationScreen
import com.pasajeya.app.feature.auth.ui.verification.VerificationViewModel
import com.pasajeya.app.feature.auth.ui.welcome.WelcomeScreen
import com.pasajeya.app.feature.benefit.data.CarneImageAnalyzer
import com.pasajeya.app.feature.benefit.domain.BenefitRepository
import com.pasajeya.app.feature.benefit.domain.model.BenefitRequestState
import com.pasajeya.app.feature.benefit.domain.model.BenefitStatus
import com.pasajeya.app.feature.benefit.domain.model.UserBenefit
import com.pasajeya.app.feature.benefit.ui.BenefitScreen
import com.pasajeya.app.feature.benefit.ui.BenefitViewModel
import com.pasajeya.app.feature.claims.domain.ClaimRepository
import com.pasajeya.app.feature.claims.ui.ClaimScreen
import com.pasajeya.app.feature.claims.ui.ClaimViewModel
import com.pasajeya.app.feature.company.domain.CompanyClaim
import com.pasajeya.app.feature.company.domain.CompanyDashboard
import com.pasajeya.app.feature.company.domain.CompanyRepository
import com.pasajeya.app.feature.company.domain.CompanyUnit
import com.pasajeya.app.feature.company.ui.CompanyHomeScreen
import com.pasajeya.app.feature.company.ui.CompanyViewModel
import com.pasajeya.app.feature.trip.domain.TripRepository
import com.pasajeya.app.feature.trip.domain.model.FareBenefit
import com.pasajeya.app.feature.trip.domain.model.FareBreakdown
import com.pasajeya.app.feature.trip.domain.model.Trip
import com.pasajeya.app.feature.trip.ui.summary.TripSummaryScreen
import com.pasajeya.app.feature.trip.ui.summary.TripSummaryViewModel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Capturas de las pantallas reales para el video de demostracion. Usan datos inventados:
 * ningun DNI ni correo de una persona real. Solo corren con -Pscreens=true.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi", application = Application::class)
class DemoScreensTest {

    @get:Rule
    val compose = createComposeRule()

    private val out = "build/demo"

    private val passenger = AuthUser(uid = "demo-pasajero", email = "lucia.quispe@ucsm.edu.pe", emailVerified = true)

    @Before
    fun onlyWhenAsked() {
        assumeTrue(System.getProperty("pasajeya.screens") == "true")
    }

    private fun tall(heightDp: Int) = RuntimeEnvironment.setQualifiers("+h${heightDp}dp")

    private fun show(name: String, content: @Composable () -> Unit) {
        compose.setContent { PasajeYaTheme { content() } }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_500)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("$out/$name.png")
    }

    private fun auth(user: AuthUser? = passenger): AuthRepository = mockk(relaxed = true) {
        every { currentUser() } returns user
        every { authState } returns flowOf(user)
    }

    private fun account(): AccountRepository = mockk(relaxed = true) {
        every { deviceSession } returns MutableStateFlow(null)
        every { observeUserProfile(any()) } returns emptyFlow()
        every { observeRemoteSession(any()) } returns emptyFlow()
        coEvery { loadActiveRoutes() } returns listOf(
            RouteOption("ruta-1", "Ruta Alto Cayma - Cercado - UNSA", 18),
            RouteOption("ruta-2", "Ruta Cerro Colorado - Cercado", 22)
        )
    }

    private fun session() = SessionActionsViewModel(auth(), account())

    private fun registerVm(): RegisterViewModel {
        val passwords = mockk<CommonPasswordsProvider>(relaxed = true)
        return RegisterViewModel(
            auth(null), account(), mockk<RegistrationRepository>(relaxed = true),
            mockk<DocumentTextRecognizer>(relaxed = true), passwords,
            mockk<DeviceSessionRepository>(relaxed = true)
        )
    }

    // ---------- Acceso

    @Test fun s01_bienvenida() = show("01_bienvenida") { WelcomeScreen(onLogin = {}, onCreateAccount = {}) }

    @Test fun s02_login() {
        val vm = LoginViewModel(auth(null), account(), mockk(relaxed = true))
        show("02_login_vacio") { LoginScreen({}, {}, {}, {}, viewModel = vm) }
    }

    @Test fun s03_login_lleno() {
        val vm = LoginViewModel(auth(null), account(), mockk(relaxed = true))
        vm.onEmailChange("lucia.quispe@ucsm.edu.pe")
        vm.onPasswordChange("Pasaje.Ya2026")
        show("03_login_lleno") { LoginScreen({}, {}, {}, {}, viewModel = vm) }
    }

    @Test fun s04_rol() = show("04_rol") { RoleSelectionScreen({}, {}, {}, {}, viewModel = session()) }

    @Test fun s05_registro_pasajero() {
        tall(2100)
        val vm = registerVm()
        vm.onRoleChange(UserRole.PASSENGER)
        vm.onFullNameChange("Lucía Quispe Mamani")
        vm.onDniChange("12345678")
        vm.onBirthDateChange("15/03/2005")
        vm.onBenefitTypeChange(BenefitType.UNIVERSITY)
        vm.onEmailChange("lucia.quispe@ucsm.edu.pe")
        vm.onPasswordChange("Pasaje.Ya2026")
        vm.onConfirmPasswordChange("Pasaje.Ya2026")
        show("05_registro_pasajero") { RegisterScreen({}, {}, {}, viewModel = vm) }
    }

    @Test fun s06_registro_conductor() {
        tall(2400)
        val vm = registerVm()
        vm.onRoleChange(UserRole.DRIVER)
        vm.onFullNameChange("Carlos Huamán Flores")
        vm.onDniChange("87654321")
        vm.onBirthDateChange("02/08/1988")
        vm.onLicenseNumberChange("Q87654321")
        vm.onLicenseCategoryChange("A-IIb")
        vm.onPlateChange("V2A123")
        vm.onRouteChange("ruta-1")
        vm.onCompanyRucChange("20123456789")
        vm.onEmailChange("carlos.conductor@gmail.com")
        show("06_registro_conductor") { RegisterScreen({}, {}, {}, viewModel = vm) }
    }

    @Test fun s07_registro_operador() {
        tall(1800)
        val vm = registerVm()
        vm.onRoleChange(UserRole.COMPANY)
        vm.onBusinessNameChange("Transportes Misti S.A.C.")
        vm.onRucChange("20123456789")
        vm.onEmailChange("gerencia@transportesmisti.pe")
        show("07_registro_operador") { RegisterScreen({}, {}, {}, viewModel = vm) }
    }

    @Test fun s08_verificacion() {
        val user = AuthUser("demo-pasajero", "lucia.quispe@ucsm.edu.pe", emailVerified = false)
        val a = auth(user)
        coEvery { a.reloadUser() } returns user
        show("08_verificacion") { VerificationScreen(onNavigate = {}, viewModel = VerificationViewModel(a, account())) }
    }

    // ---------- Medio pasaje

    private fun benefitVm(benefit: UserBenefit?, request: BenefitRequestState?): BenefitViewModel {
        val repo = mockk<BenefitRepository>(relaxed = true) {
            every { observeUserBenefit(any()) } returns flowOf(benefit)
            every { observeBenefitRequest(any()) } returns flowOf(request)
        }
        return BenefitViewModel(auth(), account(), repo, CarneImageAnalyzer())
    }

    @Test fun s09_beneficio_inicio() = show("09_beneficio_inicio") {
        BenefitScreen({}, {}, viewModel = benefitVm(UserBenefit(BenefitStatus.NONE), null))
    }

    @Test fun s10_beneficio_correo() = show("10_beneficio_correo") {
        BenefitScreen({}, {}, viewModel = benefitVm(
            UserBenefit(BenefitStatus.PENDING_CODE, kind = "university"),
            BenefitRequestState(stage = "email_link_sent", expiresAtMillis = null, attempts = 1, institutionalEmail = "lucia.quispe@ucsm.edu.pe")
        ))
    }

    @Test fun s11_beneficio_activo() = show("11_beneficio_activo") {
        BenefitScreen({}, {}, viewModel = benefitVm(
            UserBenefit(BenefitStatus.APPROVED, kind = "university", validUntilMillis = 1_798_675_200_000), null
        ))
    }

    // ---------- Viaje

    private val trip = Trip(
        id = "viaje-demo", passengerUid = "demo-pasajero", operatorUid = "demo-conductor", shiftId = "turno-demo",
        routeId = "ruta-1", status = "closed", reviewReason = null,
        startedAtMillis = 1_795_946_400_000, endedAtMillis = 1_795_947_480_000, distanceMeters = 4_120.0,
        passengerFirstName = "Lucía", passengerAge = 21, fareType = "university",
        boardingStopIndex = 2, boardingStopName = "Plaza Cayma", alightingStopIndex = 9, alightingStopName = "Universidad Católica",
        fareBreakdown = FareBreakdown(
            distanceMeters = 4_120.0, baseFarePerKmCents = 9, fuelIndex = 0.97, calculatedCents = 96,
            officialFareCents = 130, regularCents = 100,
            benefit = FareBenefit(kind = "university", percent = 50, officialUniversityFareCents = 65, discountCents = 50, isStudent = true),
            totalCents = 50, capped = false, minApplied = false, fareVersionId = "diesel-2026-11-28"
        ),
        heldAmountCents = 500
    )

    private fun trips(): TripRepository = mockk(relaxed = true) {
        every { observeTrip(any()) } returns flowOf(trip)
        coEvery { loadRouteName(any()) } returns "Ruta Alto Cayma - Cercado - UNSA"
    }

    @Test fun s12_resumen_viaje() {
        tall(1500)
        val vm = TripSummaryViewModel(SavedStateHandle(mapOf("tripId" to "viaje-demo")), trips())
        show("12_resumen_viaje") { TripSummaryScreen(viewModel = vm, onClaim = {}, onBack = {}) }
    }

    @Test fun s13_reclamo() {
        tall(1400)
        val claims = mockk<ClaimRepository>(relaxed = true) { every { observeClaimByTripId(any()) } returns flowOf(null) }
        val vm = ClaimViewModel(claims, trips(), auth())
        show("13_reclamo") { ClaimScreen(tripId = "viaje-demo", onBack = {}, viewModel = vm) }
    }

    // ---------- Empresa operadora

    @Test fun s14_empresa() {
        tall(2600)
        val company = AuthUser("demo-empresa", "gerencia@transportesmisti.pe", true)
        val repo = mockk<CompanyRepository>(relaxed = true) {
            coEvery { loadDashboard(any()) } returns CompanyDashboard(
                businessName = "Transportes Misti S.A.C.", ruc = "20123456789",
                units = listOf(
                    CompanyUnit("c1", "Carlos Huamán Flores", "V2A123", "ruta-1", verified = true),
                    CompanyUnit("c2", "Rosa Ticona Apaza", "V2B456", "ruta-1", verified = true),
                    CompanyUnit("c3", "Jorge Mamani Ccama", "V2C789", "ruta-2", verified = false)
                ),
                tripsToday = 186, chargedTodayCents = 18_430, monthlySubscriptionCents = 9_000,
                dailyPerUnitCents = 100, discountPercent = 0, monthlySavingCents = 0,
                claims = listOf(CompanyClaim("r1", "overcharge", "V2A123", 1_795_940_000_000))
            )
        }
        show("14_empresa") {
            CompanyHomeScreen(onNavigate = {}, viewModel = CompanyViewModel(auth(company), repo), sessionViewModel = session())
        }
    }
}
