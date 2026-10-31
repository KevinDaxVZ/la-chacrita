package pe.lachacrita.mapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.stereotype.Component;
import pe.lachacrita.dto.CatalogDto.FarmCard;
import pe.lachacrita.dto.CatalogDto.FarmRef;
import pe.lachacrita.dto.CatalogDto.MyProductOut;
import pe.lachacrita.dto.CatalogDto.ProductOut;
import pe.lachacrita.dto.CatalogDto.Rating;
import pe.lachacrita.dto.CatalogDto.ReviewOut;
import pe.lachacrita.dto.FarmDto.MyFarmOut;
import pe.lachacrita.model.Farm;
import pe.lachacrita.model.Product;
import pe.lachacrita.model.Review;
import pe.lachacrita.model.Unit;
import pe.lachacrita.support.Geo;
import pe.lachacrita.support.Phones;
import pe.lachacrita.support.Times;

/**
 * Convierte entidades en respuestas públicas. Aquí se decide qué NO sale:
 * la ubicación exacta de la chacra (solo distancia redondeada) ni el apellido completo.
 */
@Component
public class CatalogMapper {

    public double km(Farm farm, double lat, double lng) {
        return Geo.roundedKm(Geo.distanceKm(lat, lng, farm.getLat(), farm.getLng()));
    }

    public ProductOut product(Product p, FarmRef farm) {
        BigDecimal perKg = null;
        if (p.getUnit() == Unit.KG) {
            perKg = p.getPrice();
        } else if (p.getUnitKg() != null && p.getUnitKg().signum() > 0) {
            perKg = p.getPrice().divide(p.getUnitKg(), 2, RoundingMode.HALF_EVEN);
        }
        return new ProductOut(p.getId(), p.getName(), p.getBase().getSlug(), p.getBase().getCategory().getSlug(),
                p.getVariety(), p.getDescription(), p.getImage(), p.getPrice(), p.getUnit(), p.getUnitKg(), perKg,
                p.getMinQty(), p.getStep(), p.getStock(), farm);
    }

    public MyProductOut myProduct(Product p) {
        return new MyProductOut(product(p, null), p.isActive(), p.isHidden(), p.getPhotoUrl());
    }

    public FarmRef farmRef(Farm farm, Rating rating, double lat, double lng) {
        return new FarmRef(farm.getSlug(), farm.getName(), farm.getDistrict(), farm.isVerified(), rating,
                km(farm, lat, lng));
    }

    public FarmCard farmCard(Farm farm, Rating rating, double lat, double lng, List<String> productNames) {
        return new FarmCard(farm.getSlug(), farm.getName(), Phones.shortName(farm.getUser().getFullName()),
                farm.getDistrict(), farm.getCoverUrl(), farm.getPhotoUrl(), farm.isVerified(), rating,
                km(farm, lat, lng), productNames, farm.isOffersPickup(), farm.isOffersDelivery(),
                farm.isOffersMeetup());
    }

    public ReviewOut review(Review r) {
        return new ReviewOut(r.getId(), Phones.firstName(r.getAuthor().getFullName()), r.getStars(), r.getComment(),
                Times.iso(r.getCreatedAt()));
    }

    public MyFarmOut myFarm(Farm f) {
        return new MyFarmOut(f.getId(), f.getSlug(), f.getName(), f.getDescription(), f.getPhotoUrl(),
                f.getCoverUrl(), f.getDistrict(), f.getLat(), f.getLng(), f.isVerified(), f.isHidden(),
                f.getMinOrder(), f.isOffersPickup(), f.isOffersDelivery(), f.getDeliveryFee(),
                f.getDeliveryRadiusKm(), f.isOffersMeetup(), f.getMeetupPlace(), f.getMeetupDay());
    }

    public String memberSince(Farm farm) {
        return farm.getCreatedAt().atOffset(ZoneOffset.UTC).toLocalDate().toString();
    }
}
