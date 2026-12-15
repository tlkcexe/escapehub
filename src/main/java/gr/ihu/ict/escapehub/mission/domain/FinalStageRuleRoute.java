package gr.ihu.ict.escapehub.mission.domain;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.Objects;

@Entity
@Table(name = "final_stage_rule_routes")
public class FinalStageRuleRoute {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rule_id", nullable = false)
    private FinalStageRule rule;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "route_id", nullable = false)
    private Route route;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "required_evidence_id")
    private Evidence requiredEvidence;

    @Column(name = "combination_order", nullable = false)
    private int combinationOrder;

    protected FinalStageRuleRoute() {
        // Required by JPA
    }

    @SuppressFBWarnings("EI_EXPOSE_REP2")
    public FinalStageRuleRoute(Route route, Evidence requiredEvidence, int combinationOrder) {
        this.route = Objects.requireNonNull(route, "route must not be null");
        this.requiredEvidence = requiredEvidence;
        this.combinationOrder = combinationOrder;
    }

    void assignRule(FinalStageRule rule) {
        this.rule = rule;
    }

    public Long getId() {
        return id;
    }

    @SuppressFBWarnings("EI_EXPOSE_REP")
    public FinalStageRule getRule() {
        return rule;
    }

    @SuppressFBWarnings("EI_EXPOSE_REP")
    public Route getRoute() {
        return route;
    }

    @SuppressFBWarnings("EI_EXPOSE_REP")
    public Evidence getRequiredEvidence() {
        return requiredEvidence;
    }

    public int getCombinationOrder() {
        return combinationOrder;
    }
}
