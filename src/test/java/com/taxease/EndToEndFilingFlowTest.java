package com.taxease;

import com.taxease.dto.enums.AgeCategory;
import com.taxease.dto.enums.EmploymentType;
import com.taxease.dto.request.*;
import com.taxease.dto.response.*;
import com.taxease.entity.*;
import com.taxease.entity.enums.RegimeType;
import com.taxease.repository.*;
import com.taxease.security.JwtTokenProvider;
import com.taxease.security.UserPrincipal;
import com.taxease.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class EndToEndFilingFlowTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private UserService userService;

    @Autowired
    private IncomeService incomeService;

    @Autowired
    private DeductionService deductionService;

    @Autowired
    private TaxCalculationService taxCalculationService;

    @Autowired
    private TaxComparisonService taxComparisonService;

    @Autowired
    private IncomeCategoryRepository incomeCategoryRepository;

    @Autowired
    private DeductionCategoryRepository deductionCategoryRepository;

    @Autowired
    private FinancialYearRepository financialYearRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    private FinancialYear fy202425;
    private IncomeCategory salaryCat;
    private DeductionCategory sec80cCat;

    @BeforeEach
    void setUp() {
        fy202425 = financialYearRepository.findByYearCode("2024-25").orElse(null);
        if (fy202425 == null) {
            fy202425 = financialYearRepository.save(FinancialYear.builder()
                    .yearCode("2024-25")
                    .assessmentYear("2025-26")
                    .startDate(java.time.LocalDate.of(2024, 4, 1))
                    .endDate(java.time.LocalDate.of(2025, 3, 31))
                    .isCurrent(true)
                    .isFilingActive(true)
                    .build());
        }

        salaryCat = incomeCategoryRepository.findByCategoryCode("SALARY").orElseGet(() ->
                incomeCategoryRepository.save(IncomeCategory.builder()
                        .categoryCode("SALARY")
                        .categoryName("Income from Salary")
                        .description("Salary and allowances")
                        .displayOrder(1)
                        .isActive(true)
                        .build())
        );

        sec80cCat = deductionCategoryRepository.findBySectionCode("80C").orElseGet(() ->
                deductionCategoryRepository.save(DeductionCategory.builder()
                        .sectionCode("80C")
                        .sectionName("Life Insurance, PPF, EPF, ELSS")
                        .statutoryCap(new BigDecimal("150000.00"))
                        .displayOrder(1)
                        .isActive(true)
                        .build())
        );
    }

    @Test
    @DisplayName("End-to-End User Flow: Register -> Login -> Add Income -> Add Deduction -> Calculate -> Compare -> History")
    void testCompleteFilingFlow() {
        String testEmail = "test.taxpayer." + System.currentTimeMillis() + "@taxease.com";

        // Step 1: Register
        RegisterRequest registerRequest = RegisterRequest.builder()
                .fullName("Vikramaditya Roy")
                .email(testEmail)
                .password("SecurePass@123")
                .panNumber("ABCDE1234F")
                .employmentType("SALARIED")
                .isMetroCity(true)
                .build();

        AuthResponse regResponse = authService.register(registerRequest);
        assertThat(regResponse).isNotNull();
        assertThat(regResponse.getAccessToken()).isNotBlank();
        assertThat(regResponse.getEmail()).isEqualTo(testEmail);

        // Step 2: Login
        LoginRequest loginRequest = LoginRequest.builder()
                .email(testEmail)
                .password("SecurePass@123")
                .build();

        AuthResponse loginResponse = authService.login(loginRequest);
        assertThat(loginResponse).isNotNull();
        assertThat(loginResponse.getAccessToken()).isNotBlank();

        User user = userRepository.findByEmail(testEmail).orElseThrow();
        UserPrincipal principal = UserPrincipal.create(user);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);

        // Step 3: Get Profile
        UserProfileResponse profile = userService.getCurrentUserProfile(principal);
        assertThat(profile).isNotNull();
        assertThat(profile.getFullName()).isEqualTo("Vikramaditya Roy");
        assertThat(profile.getPanNumber()).isEqualTo("ABCDE1234F");

        // Step 4: Add Income Stream
        IncomeRequest incomeReq = IncomeRequest.builder()
                .financialYear("2024-25")
                .categoryId(salaryCat.getId())
                .sourceName("Tech Mahindra Ltd Salary")
                .grossAmount(new BigDecimal("1200000.00"))
                .exemptAmount(BigDecimal.ZERO)
                .incomeDate(java.time.LocalDate.of(2024, 10, 1))
                .description("Monthly compensation")
                .build();

        IncomeResponse incomeResponse = incomeService.createIncome(incomeReq, principal);
        assertThat(incomeResponse).isNotNull();
        assertThat(incomeResponse.getGrossAmount()).isEqualByComparingTo("1200000.00");
        assertThat(incomeResponse.getTaxableAmount()).isEqualByComparingTo("1200000.00");

        // Step 5: Add Deduction Claim
        DeductionRequest dedReq = DeductionRequest.builder()
                .financialYear("2024-25")
                .categoryId(sec80cCat.getId())
                .investmentName("SBI Long Term Equity ELSS")
                .declaredAmount(new BigDecimal("180000.00")) // Exceeds 1.5L cap
                .investmentDate(java.time.LocalDate.of(2024, 11, 15))
                .description("Folio #ELSS-8871")
                .build();

        DeductionResponse dedResponse = deductionService.createDeduction(dedReq, principal);
        assertThat(dedResponse).isNotNull();
        assertThat(dedResponse.getDeclaredAmount()).isEqualByComparingTo("180000.00");
        assertThat(dedResponse.getEligibleAmount()).isEqualByComparingTo("150000.00"); // Properly capped at 1.5L!

        // Step 6: Calculate Tax (New Regime)
        TaxCalculationRequest calcReq = TaxCalculationRequest.builder()
                .financialYear("2024-25")
                .regime(RegimeType.NEW_REGIME)
                .ageCategory(AgeCategory.GENERAL)
                .grossSalary(new BigDecimal("1200000.00"))
                .section80C(new BigDecimal("150000.00"))
                .saveCalculation(true)
                .notes("End-to-End Test Calculation")
                .build();

        TaxCalculationResult calcResult = taxCalculationService.calculateAndSaveTax(calcReq, principal);
        assertThat(calcResult).isNotNull();
        assertThat(calcResult.getTotalIncome()).isEqualByComparingTo("1200000.00");
        assertThat(calcResult.getStandardDeduction()).isEqualByComparingTo("75000.00");
        assertThat(calcResult.getTaxableIncome()).isEqualByComparingTo("1125000.00");
        assertThat(calcResult.getFinalEstimatedLiability()).isGreaterThan(BigDecimal.ZERO);
        assertThat(calcResult.getCalculationReferenceUuid()).isNotBlank();

        // Step 7: Compare Regimes
        TaxCompareRequest compareReq = TaxCompareRequest.builder()
                .financialYear("2024-25")
                .grossSalary(new BigDecimal("1200000.00"))
                .section80C(new BigDecimal("150000.00"))
                .saveComparison(true)
                .build();

        TaxComparisonResult compResult = taxComparisonService.compareRegimes(compareReq, principal);
        assertThat(compResult).isNotNull();
        assertThat(compResult.getNewRegime()).isNotNull();
        assertThat(compResult.getOldRegime()).isNotNull();
        assertThat(compResult.getRecommendedRegime()).isNotNull();
        assertThat(compResult.getTaxSavings()).isGreaterThan(BigDecimal.ZERO);
        assertThat(compResult.getDisclaimer()).contains("not constitute formal legal or professional tax advice");

        // Step 8: View Calculation History
        List<TaxCalculationSummaryResponse> history =
                taxCalculationService.getUserCalculationHistory("2024-25", principal);
        assertThat(history).isNotEmpty();
        assertThat(history.get(0).getFinancialYear()).isEqualTo("2024-25");

        // Step 9: Retrieve Detail By UUID
        TaxCalculationResult retrieved =
                taxCalculationService.getCalculationByUuid(calcResult.getCalculationReferenceUuid(), principal);
        assertThat(retrieved).isNotNull();
        assertThat(retrieved.getCalculationId()).isEqualTo(calcResult.getCalculationId());
        assertThat(retrieved.getSlabWiseCalculation()).isNotEmpty();
    }
}
