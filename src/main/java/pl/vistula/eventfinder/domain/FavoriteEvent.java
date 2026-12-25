package pl.vistula.eventfinder.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "favorite_events")
public class FavoriteEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private AppUser owner;

    @Column(nullable = false)
    private String externalEventId;

    @Column(nullable = false)
    private String name;

    private Instant startsAt;

    private Instant endsAt;

    private String venueName;

    private String city;

    private String categoryKey;

    private String categoryName;

    @Column(length = 2048)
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
    }

    public FavoriteEvent(AppUser owner, String externalEventId, String name, Instant startsAt, Instant endsAt,
                          String venueName, String city, String categoryKey, String categoryName,
                          String imageUrl, Double latitude, Double longitude, Boolean isFree,
                          String currency, Long minPriceMinor, String notes) {
        this.owner = owner;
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

    public AppUser getOwner() {
        return owner;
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
