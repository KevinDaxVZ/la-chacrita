package pe.lachacrita.service;

import java.util.List;
import org.springframework.web.multipart.MultipartFile;
import pe.lachacrita.dto.CatalogDto.MyProductOut;
import pe.lachacrita.dto.CatalogDto.ProductIn;
import pe.lachacrita.dto.CatalogDto.ProductUpdate;
import pe.lachacrita.dto.FarmDto.FarmIn;
import pe.lachacrita.dto.FarmDto.FarmSummary;
import pe.lachacrita.dto.FarmDto.FarmUpdate;
import pe.lachacrita.dto.FarmDto.MyFarmOut;
import pe.lachacrita.model.Farm;
import pe.lachacrita.model.User;

/** La chacra del usuario actual: perfil, productos y resumen de ventas. */
public interface MyFarmService {

    MyFarmOut create(User user, FarmIn data);

    Farm require(User user);

    MyFarmOut get(User user);

    MyFarmOut update(User user, FarmUpdate data);

    MyFarmOut uploadPhoto(User user, String kind, MultipartFile file);

    List<MyProductOut> products(User user);

    MyProductOut createProduct(User user, ProductIn data);

    MyProductOut updateProduct(User user, Long productId, ProductUpdate data);

    MyProductOut uploadProductPhoto(User user, Long productId, MultipartFile file);

    FarmSummary summary(User user);
}
