package pe.lachacrita.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/** Oferta de un agricultor sobre un producto base ("Naranja huando a S/ 2.20 el kilo"). */
@Entity
@Table(name = "products")
public class Product extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "farm_id")
    private Farm farm;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "base_product_id")
    private BaseProduct base;

    private String variety;  // "huando", "amarilla", "hass"
    private String description = "";
    private String photoUrl;  // vacío = foto del producto base
    private BigDecimal price;

    @Enumerated(EnumType.STRING)
    private Unit unit;

    private BigDecimal unitKg;  // "saco de 50 kg"
    private BigDecimal minQty = BigDecimal.ONE;
    private BigDecimal step = BigDecimal.ONE;
    private BigDecimal stock;

    @Column(name = "is_active")
    private boolean active = true;  // false = pausado por el agricultor

    private boolean hidden;  // ocultado por el administrador
    private String searchText = "";

    protected Product() {
    }

    public Product(Farm farm, BaseProduct base) {
        this.farm = farm;
        this.base = base;
    }

    public String getName() {
        return variety == null ? base.getName() : base.getName() + " " + variety;
    }

    public String getImage() {
        return photoUrl != null ? photoUrl : base.getPhotoUrl();
    }

    public Long getId() {
        return id;
    }

    public Farm getFarm() {
        return farm;
    }

    public void setFarm(Farm farm) {
        this.farm = farm;
    }

    public BaseProduct getBase() {
        return base;
    }

    public void setBase(BaseProduct base) {
        this.base = base;
    }

    public String getVariety() {
        return variety;
    }

    public void setVariety(String variety) {
        this.variety = variety;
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

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Unit getUnit() {
        return unit;
    }

    public void setUnit(Unit unit) {
        this.unit = unit;
    }

    public BigDecimal getUnitKg() {
        return unitKg;
    }

    public void setUnitKg(BigDecimal unitKg) {
        this.unitKg = unitKg;
    }

    public BigDecimal getMinQty() {
        return minQty;
    }

    public void setMinQty(BigDecimal minQty) {
        this.minQty = minQty;
    }

    public BigDecimal getStep() {
        return step;
    }

    public void setStep(BigDecimal step) {
        this.step = step;
    }

    public BigDecimal getStock() {
        return stock;
    }

    public void setStock(BigDecimal stock) {
        this.stock = stock;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isHidden() {
        return hidden;
    }

    public void setHidden(boolean hidden) {
        this.hidden = hidden;
    }

    public String getSearchText() {
        return searchText;
    }

    public void setSearchText(String searchText) {
        this.searchText = searchText;
    }
}
