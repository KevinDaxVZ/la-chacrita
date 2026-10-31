package pe.lachacrita.model;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/** Perfil de chacra: lo que convierte a un usuario en agricultor (1:1 con User). */
@Entity
@Table(name = "farms")
public class Farm extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id")
    private User user;

    private String slug;
    private String name;
    private String description = "";
    private String photoUrl;
    private String coverUrl;
    private String district;
    // Ubicación exacta: nunca sale en la API pública (solo distrito y distancia)
    private double lat;
    private double lng;
    private boolean verified;
    private boolean hidden;
    private BigDecimal minOrder;

    // Formas de entrega que ofrece
    private boolean offersPickup = true;
    private boolean offersDelivery;
    private BigDecimal deliveryFee = BigDecimal.ZERO;
    private int deliveryRadiusKm = 10;
    private boolean offersMeetup;
    private String meetupPlace;
    private String meetupDay;

    private String searchText = "";

    protected Farm() {
    }

    public Farm(User user, String slug) {
        this.user = user;
        this.slug = slug;
    }

    public boolean offers(DeliveryType type) {
        return switch (type) {
            case PICKUP -> offersPickup;
            case DELIVERY -> offersDelivery;
            case MEETUP -> offersMeetup;
        };
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public void setPhotoUrl(String photoUrl) {
        this.photoUrl = photoUrl;
    }

    public String getCoverUrl() {
        return coverUrl;
    }

    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl;
    }

    public String getDistrict() {
        return district;
    }

    public void setDistrict(String district) {
        this.district = district;
    }

    public double getLat() {
        return lat;
    }

    public void setLat(double lat) {
        this.lat = lat;
    }

    public double getLng() {
        return lng;
    }

    public void setLng(double lng) {
        this.lng = lng;
    }

    public boolean isVerified() {
        return verified;
    }

    public void setVerified(boolean verified) {
        this.verified = verified;
    }

    public boolean isHidden() {
        return hidden;
    }

    public void setHidden(boolean hidden) {
        this.hidden = hidden;
    }

    public BigDecimal getMinOrder() {
        return minOrder;
    }

    public void setMinOrder(BigDecimal minOrder) {
        this.minOrder = minOrder;
    }

    public boolean isOffersPickup() {
        return offersPickup;
    }

    public void setOffersPickup(boolean offersPickup) {
        this.offersPickup = offersPickup;
    }

    public boolean isOffersDelivery() {
        return offersDelivery;
    }

    public void setOffersDelivery(boolean offersDelivery) {
        this.offersDelivery = offersDelivery;
    }

    public BigDecimal getDeliveryFee() {
        return deliveryFee;
    }

    public void setDeliveryFee(BigDecimal deliveryFee) {
        this.deliveryFee = deliveryFee;
    }

    public int getDeliveryRadiusKm() {
        return deliveryRadiusKm;
    }

    public void setDeliveryRadiusKm(int deliveryRadiusKm) {
        this.deliveryRadiusKm = deliveryRadiusKm;
    }

    public boolean isOffersMeetup() {
        return offersMeetup;
    }

    public void setOffersMeetup(boolean offersMeetup) {
        this.offersMeetup = offersMeetup;
    }

    public String getMeetupPlace() {
        return meetupPlace;
    }

    public void setMeetupPlace(String meetupPlace) {
        this.meetupPlace = meetupPlace;
    }

    public String getMeetupDay() {
        return meetupDay;
    }

    public void setMeetupDay(String meetupDay) {
        this.meetupDay = meetupDay;
    }

    public String getSearchText() {
        return searchText;
    }

    public void setSearchText(String searchText) {
        this.searchText = searchText;
    }
}
