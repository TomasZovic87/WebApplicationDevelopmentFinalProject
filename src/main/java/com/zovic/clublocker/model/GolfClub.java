package com.zovic.clublocker.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "golf_club")
public class GolfClub {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "Please choose a brand.")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Brand brand;

    @NotBlank(message = "Model name is required.")
    @Size(max = 60, message = "Model name must be 60 characters or fewer.")
    @Column(nullable = false, length = 60)
    private String model;

    @NotNull(message = "Please choose a club type.")
    @Enumerated(EnumType.STRING)
    @Column(name = "club_type", nullable = false)
    private ClubType clubType;

    @NotNull(message = "Release year is required.")
    @Min(value = 2000, message = "Release year must be 2000 or later.")
    @Max(value = 2027, message = "Release year can not be later than 2027.")
    @Column(name = "release_year", nullable = false)
    private Integer releaseYear;

    @NotNull(message = "Loft is required.")
    @DecimalMin(value = "0.0", message = "Loft must be between 0 and 64 degrees.")
    @DecimalMax(value = "64.0", message = "Loft must be between 0 and 64 degrees.")
    @Column(nullable = false)
    private Double loft;

    @NotNull(message = "Price is required.")
    @DecimalMin(value = "1.00", message = "Price must be at least $1.00.")
    @DecimalMax(value = "3000.00", message = "Price can not be more than $3,000.00.")
    @Digits(integer = 4, fraction = 2, message = "Price can have at most 2 decimal places.")
    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal price;

    @Size(max = 500, message = "Notes must be 500 characters or fewer.")
    @Column(length = 500)
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /** The account that added this club (null for the seeded catalogue entries). */
    @ManyToOne
    @JoinColumn(name = "created_by")
    private User createdBy;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    /** Copies only the user-editable fields (never id, createdAt or createdBy). */
    public void updateFrom(GolfClub other) {
        this.brand = other.brand;
        this.model = other.model;
        this.clubType = other.clubType;
        this.releaseYear = other.releaseYear;
        this.loft = other.loft;
        this.price = other.price;
        this.notes = other.notes;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Brand getBrand() { return brand; }
    public void setBrand(Brand brand) { this.brand = brand; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public ClubType getClubType() { return clubType; }
    public void setClubType(ClubType clubType) { this.clubType = clubType; }

    public Integer getReleaseYear() { return releaseYear; }
    public void setReleaseYear(Integer releaseYear) { this.releaseYear = releaseYear; }

    public Double getLoft() { return loft; }
    public void setLoft(Double loft) { this.loft = loft; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public User getCreatedBy() { return createdBy; }
    public void setCreatedBy(User createdBy) { this.createdBy = createdBy; }
}
