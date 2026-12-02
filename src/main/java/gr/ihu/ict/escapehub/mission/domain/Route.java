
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
@Table(name = "routes")
public class Route {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mission_id", nullable = false)
    private Mission mission;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    protected Route() {
        // Required by JPA
    }

    public Route(Mission mission, String title,
                 String description) {
        this.mission = mission;
        this.title = title;
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public Mission getMission() {
        return mission;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }
}
