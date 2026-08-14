package com.taxease;

import com.taxease.dto.request.CreateIncomeRequest;
import com.taxease.dto.request.UpdateIncomeRequest;
import com.taxease.dto.response.IncomeResponse;
import com.taxease.dto.response.IncomeSummaryResponse;
import com.taxease.entity.FinancialYear;
import com.taxease.entity.Income;
import com.taxease.entity.IncomeCategory;
import com.taxease.entity.User;
import com.taxease.exception.ResourceForbiddenException;
import com.taxease.exception.ResourceNotFoundException;
import com.taxease.repository.FinancialYearRepository;
import com.taxease.repository.IncomeCategoryRepository;
import com.taxease.repository.IncomeRepository;
import com.taxease.repository.UserRepository;
import com.taxease.security.ResourceOwnershipGuard;
import com.taxease.security.UserPrincipal;
import com.taxease.service.impl.IncomeServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IncomeServiceTest {

    @Mock
    private IncomeRepository incomeRepository;

    @Mock
    private IncomeCategoryRepository incomeCategoryRepository;

    @Mock
    private FinancialYearRepository financialYearRepository;

    @Mock
    private UserRepository userRepository;

    @Spy
    private ResourceOwnershipGuard ownershipGuard;

    @InjectMocks
    private IncomeServiceImpl incomeService;

    private User user;
    private User otherUser;
    private UserPrincipal principal;
    private FinancialYear fy;
    private IncomeCategory salaryCat;
    private IncomeCategory interestCat;
    private Income income1;

    @BeforeEach
    void setUp() {
        user = User.builder().id(10L).email("user@taxease.com").fullName("Test User").build();
        otherUser = User.builder().id(20L).email("other@taxease.com").fullName("Other User").build();

        principal = UserPrincipal.builder()
                .id(10L)
                .email("user@taxease.com")
                .authorities(Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER")))
                .build();

        fy = FinancialYear.builder().id(1L).yearCode("2024-25").assessmentYear("2025-26").build();

        salaryCat = IncomeCategory.builder().id(1L).categoryCode("SALARY").categoryName("Salary Income").build();
        interestCat = IncomeCategory.builder().id(2L).categoryCode("OTHER_SOURCES").categoryName("Interest Income").build();

        income1 = Income.builder()
                .id(101L)
                .user(user)
                .financialYear(fy)
                .incomeCategory(salaryCat)
                .sourceName("Tech Corp Salary")
                .grossAmount(new BigDecimal("1200000.00"))
                .exemptAmount(new BigDecimal("50000.00"))
                .taxableAmount(new BigDecimal("1150000.00"))
                .incomeDate(LocalDate.of(2024, 6, 30))
                .build();
    }

    @Test
    @DisplayName("Should successfully create income and compute taxable amount")
    void testCreateIncomeSuccess() {
        CreateIncomeRequest request = CreateIncomeRequest.builder()
                .financialYear("2024-25")
                .categoryId(1L)
                .sourceName("Tech Corp Salary")
                .grossAmount(new BigDecimal("1200000.00"))
                .exemptAmount(new BigDecimal("50000.00"))
                .incomeDate(LocalDate.of(2024, 6, 30))
                .build();

        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(financialYearRepository.findByYearCode("2024-25")).thenReturn(Optional.of(fy));
        when(incomeCategoryRepository.findById(1L)).thenReturn(Optional.of(salaryCat));
        when(incomeRepository.save(any(Income.class))).thenReturn(income1);

        IncomeResponse response = incomeService.createIncome(request, principal);

        assertThat(response).isNotNull();
        assertThat(response.getSourceName()).isEqualTo("Tech Corp Salary");
        assertThat(response.getGrossAmount()).isEqualByComparingTo("1200000.00");
        assertThat(response.getTaxableAmount()).isEqualByComparingTo("1150000.00");
        verify(incomeRepository, times(1)).save(any(Income.class));
    }

    @Test
    @DisplayName("Should retrieve income by ID when requester is owner")
    void testGetIncomeByIdOwner() {
        when(incomeRepository.findById(101L)).thenReturn(Optional.of(income1));

        IncomeResponse response = incomeService.getIncomeById(101L, principal);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(101L);
        assertThat(response.getSourceName()).isEqualTo("Tech Corp Salary");
    }

    @Test
    @DisplayName("Should throw ResourceForbiddenException when user attempts to read another user's income")
    void testGetIncomeByIdForbidden() {
        Income otherIncome = Income.builder()
                .id(202L)
                .user(otherUser)
                .financialYear(fy)
                .incomeCategory(salaryCat)
                .sourceName("Secret Income")
                .grossAmount(new BigDecimal("500000.00"))
                .build();

        when(incomeRepository.findById(202L)).thenReturn(Optional.of(otherIncome));

        assertThatThrownBy(() -> incomeService.getIncomeById(202L, principal))
                .isInstanceOf(ResourceForbiddenException.class)
                .hasMessageContaining("Access denied");
    }

    @Test
    @DisplayName("Should update income details and recompute taxable amount")
    void testUpdateIncomeSuccess() {
        UpdateIncomeRequest updateReq = UpdateIncomeRequest.builder()
                .grossAmount(new BigDecimal("1500000.00"))
                .exemptAmount(new BigDecimal("100000.00"))
                .build();

        when(incomeRepository.findById(101L)).thenReturn(Optional.of(income1));
        when(incomeRepository.save(any(Income.class))).thenReturn(income1);

        IncomeResponse response = incomeService.updateIncome(101L, updateReq, principal);

        assertThat(response).isNotNull();
        assertThat(income1.getGrossAmount()).isEqualByComparingTo("1500000.00");
        assertThat(income1.getTaxableAmount()).isEqualByComparingTo("1400000.00");
    }

    @Test
    @DisplayName("Should calculate aggregated summary with correct totals and percentages")
    void testGetIncomeSummary() {
        Income income2 = Income.builder()
                .id(102L)
                .user(user)
                .financialYear(fy)
                .incomeCategory(interestCat)
                .sourceName("Bank FD Interest")
                .grossAmount(new BigDecimal("300000.00"))
                .exemptAmount(BigDecimal.ZERO)
                .taxableAmount(new BigDecimal("300000.00"))
                .build();

        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(financialYearRepository.findByYearCode("2024-25")).thenReturn(Optional.of(fy));
        when(incomeRepository.findByUserAndFinancialYear(user, fy)).thenReturn(Arrays.asList(income1, income2));

        IncomeSummaryResponse summary = incomeService.getIncomeSummary("2024-25", principal);

        assertThat(summary).isNotNull();
        assertThat(summary.getTotalGrossIncome()).isEqualByComparingTo("1500000.00");
        assertThat(summary.getTotalExemptIncome()).isEqualByComparingTo("50000.00");
        assertThat(summary.getTotalTaxableIncome()).isEqualByComparingTo("1450000.00");
        assertThat(summary.getTotalIncomeEntries()).isEqualTo(2);
        assertThat(summary.getCategorySummaries()).hasSize(2);
    }
}
