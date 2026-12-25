package pl.vistula.eventfinder.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * A user-saved event. Core and category fields are a snapshot copied from the
 * Eventer.im search result at save time, since the upstream event can change
 * or disappear after it is saved.
 */
@Entity
@Table(name = "favorite_events")
public class FavoriteEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String externalEventId;

    @Column(nullable = false)
    private String name;

    private Instant startsAt;

    private Instant endsAt;

    private String venueName;

    private String city;

    private String categoryKey;

    private String categoryName;

    private String imageUrl;

    private Double latitude;

    private Double longitude;

    private Boolean isFree;

    private String currency;

    private Long minPriceMinor;

    @Column(length = 1000)
    private String notes;

    @Column(nullable = false)
    private Instant savedAt;

    protected FavoriteEvent() {
        // required by JPA
    }

    public FavoriteEvent(String externalEventId, String name, Instant startsAt, Instant endsAt,
                          String venueName, String city, String categoryKey, String categoryName,
                          String imageUrl, Double latitude, Double longitude, Boolean isFree,
                          String currency, Long minPriceMinor, String notes) {
        this.externalEventId = externalEventId;
        this.name = name;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.venueName = venueName;
        this.city = city;
        this.categoryKey = categoryKey;
        this.categoryName = categoryName;
        this.imageUrl = imageUrl;
        this.latitude = latitude;
        this.longitude = longitude;
        this.isFree = isFree;
        this.currency = currency;
        this.minPriceMinor = minPriceMinor;
        this.notes = notes;
        this.savedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getExternalEventId() {
        return externalEventId;
    }

    public String getName() {
        return name;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public Instant getEndsAt() {
        return endsAt;
    }

    public String getVenueName() {
        return venueName;
    }

    public String getCity() {
        return city;
    }

    public String getCategoryKey() {
        return categoryKey;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public Double getLatitude() {
        return latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public Boolean getIsFree() {
        return isFree;
    }

    public String getCurrency() {
        return currency;
    }

    public Long getMinPriceMinor() {
        return minPriceMinor;
    }

    public String getNotes() {
        return notes;
    }

    public Instant getSavedAt() {
        return savedAt;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
