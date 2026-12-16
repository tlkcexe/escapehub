package gr.ihu.ict.escapehub.mission.domain;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "final_stage_rules")
public class FinalStageRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "final_stage_id", nullable = false, unique = true)
    private Stage finalStage;

    @Column(name = "min_distinct_routes", nullable = false)
    private int minDistinctRoutes;

    @Enumerated(EnumType.STRING)
    @Column(name = "combination_mode", nullable = false, length = 40)
    private FinalStageCombinationMode combinationMode;

    @Column(name = "expected_answer", nullable = false, length = 500)
    private String expectedAnswer;

    @Column(name = "token_separator", nullable = false, length = 16)
    private String tokenSeparator;

    @Column(name = "case_sensitive", nullable = false)
    private boolean caseSensitive;

    @Column(name = "active", nullable = false)
    private boolean active;

    @OneToMany(mappedBy = "rule", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("combinationOrder ASC")
    private List<FinalStageRuleRoute> requiredRoutes = new ArrayList<>();

    protected FinalStageRule() {
        // Required by JPA
    }

    @SuppressFBWarnings({"EI_EXPOSE_REP2", "CT_CONSTRUCTOR_THROW"})
    public FinalStageRule(
            Stage finalStage,
            int minDistinctRoutes,
            FinalStageCombinationMode combinationMode,
            String expectedAnswer,
            String tokenSeparator,
            boolean caseSensitive,
            boolean active) {
        this.finalStage = Objects.requireNonNull(finalStage, "finalStage must not be null");
        if (minDistinctRoutes < 2) {
            throw new IllegalArgumentException("minDistinctRoutes must be at least 2");
        }
        this.minDistinctRoutes = minDistinctRoutes;
        this.combinationMode = Objects.requireNonNull(combinationMode, "combinationMode must not be null");
        this.expectedAnswer = Objects.requireNonNull(expectedAnswer, "expectedAnswer must not be null");
        this.tokenSeparator = tokenSeparator != null ? tokenSeparator : "-";
        this.caseSensitive = caseSensitive;
        this.active = active;
    }

    public void addRequiredRoute(FinalStageRuleRoute ruleRoute) {
        ruleRoute.assignRule(this);
        this.requiredRoutes.add(ruleRoute);
        this.requiredRoutes.sort(Comparator.comparingInt(FinalStageRuleRoute::getCombinationOrder));
    }

    public Long getId() {
        return id;
    }

    @SuppressFBWarnings("EI_EXPOSE_REP")
    public Stage getFinalStage() {
        return finalStage;
    }

    public int getMinDistinctRoutes() {
        return minDistinctRoutes;
    }

    public FinalStageCombinationMode getCombinationMode() {
        return combinationMode;
    }

    public String getExpectedAnswer() {
        return expectedAnswer;
    }

    public String getTokenSeparator() {
        return tokenSeparator;
    }

    public boolean isCaseSensitive() {
        return caseSensitive;
    }

    public boolean isActive() {
        return active;
    }

    public List<FinalStageRuleRoute> getRequiredRoutes() {
        return Collections.unmodifiableList(requiredRoutes);
    }
}
