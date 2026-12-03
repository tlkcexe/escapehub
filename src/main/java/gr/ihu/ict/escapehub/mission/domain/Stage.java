
package gr.ihu.ict.escapehub.mission.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "stages")
public class Stage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mission_id", nullable = false)
    private Mission mission;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "route_id")
    private Route route;

    @Column(name = "is_final", nullable = false)
    private boolean isFinal;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    protected Stage() {
        // Required by JPA
    }


    public Stage(Mission mission, Route route,
                 boolean isFinal, String title,
                 String description) {
        this.mission = mission;
        this.route = route;
        this.isFinal = isFinal;
        this.title = title;
        this.description = description;
    }


    public Long getId() {
        return id;
    }

    public Mission getMission() {
        return mission;
    }

    public Route getRoute() {
        return route;
    }

    public boolean isFinal() {
        return isFinal;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }
}
