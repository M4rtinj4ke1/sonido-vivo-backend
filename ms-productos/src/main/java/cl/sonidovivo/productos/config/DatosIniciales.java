package cl.sonidovivo.productos.config;

import cl.sonidovivo.productos.model.Categoria;
import cl.sonidovivo.productos.model.Producto;
import cl.sonidovivo.productos.repository.CategoriaRepository;
import cl.sonidovivo.productos.repository.ProductoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Carga el catálogo inicial (mismos productos que tenía el frontend) la primera vez.
 * Si la tabla ya tiene productos no hace nada.
 */
@Component
public class DatosIniciales implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);

    private final CategoriaRepository categorias;
    private final ProductoRepository productos;
    private final Map<String, Categoria> porNombre = new HashMap<>();

    public DatosIniciales(CategoriaRepository categorias, ProductoRepository productos) {
        this.categorias = categorias;
        this.productos = productos;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (categorias.count() > 0) return;
        List.of(
            "Guitarras Acústicas",
            "Guitarras Eléctricas",
            "Bajos Eléctricos",
            "Baterías",
            "Teclados y Pianos",
            "Amplificadores",
            "Micrófonos",
            "Pedales de Efectos",
            "Accesorios",
            "Estudio y Grabación"
        ).forEach(nombre -> porNombre.put(nombre, categorias.save(new Categoria(nombre))));

        p("GA001", "Guitarra Acústica Folk", "Yamaha", "Guitarras Acústicas", 149990, 18, 4, 0,
          "Sonido cálido y definido, perfecta para fingerpicking y composiciones íntimas.",
          "https://www.blupointmusic.cl/wp-content/uploads/2020/07/guitare-classique-yamaha-cg122ms.png");
        p("GA002", "Guitarra Acústica Dreadnought", "Fender", "Guitarras Acústicas", 189990, 5, 1, 15,
          "Cuerpo grande con excelente proyección de volumen y graves profundos.",
          "https://www.fender.com/cdn-cgi/image/format=auto,resize=height=auto,width=500/https://images.ctfassets.net/mdpgzc1lmx9t/BYKt7UMe776XlKhhQGmT5/ea9e727a02dbff4ddccfdf72ec50d0ca/dreadnought_body_plp_tile_v2.png");
        p("GA003", "Guitarra Acústica Clásica 4/4", "Yamaha", "Guitarras Acústicas", 129990, 12, 2, 0,
          "Cuerdas de nylon, ideal para estudiantes y música clásica o folclórica.",
          "https://cdnx.jumpseller.com/instruments/image/69265064/resize/480/480?1762098705");
        p("GA004", "Guitarra Electroacústica", "Takamine", "Guitarras Acústicas", 299990, 3, 1, 0,
          "Preamplificador integrado de alta calidad, lista para conectar y tocar en vivo.",
          "https://i5.walmartimages.cl/asr/933570b1-4852-4b78-916c-ef27f4795881.a4f43d07f8a286d07cc670417b8e9219.png?odnHeight=612&odnWidth=612&odnBg=FFFFFF");
        p("GA005", "Guitarra 3/4 Niños", "Yamaha", "Guitarras Acústicas", 99990, 0, 0, 0,
          "Tamaño reducido, perfecta para los primeros pasos musicales de los más pequeños.",
          "https://www.stockmusical.com/60807-home_default/guitarra-clasica-rocio-c16-3-4.jpg");
        p("GE001", "Guitarra Eléctrica Stratocaster", "Squier", "Guitarras Eléctricas", 219990, 15, 3, 20,
          "El diseño más icónico, versátil para rock, pop, blues y funk.",
          "https://i5.walmartimages.cl/asr/a4f54c98-ac25-4390-9159-0a4626b27c75.6441ce67cfa2eb6d123d016d18e8fd36.png?odnHeight=612&odnWidth=612&odnBg=FFFFFF");
        p("GE002", "Guitarra Eléctrica Les Paul", "Epiphone", "Guitarras Eléctricas", 349990, 4, 1, 0,
          "Cápsulas humbucker potentes, ideal para rock clásico y hard rock.",
          "https://i5.walmartimages.cl/asr/a0c115c8-7798-4399-b55b-a49bd3f2daf9.0eba58507b884d597743dd4155fdd064.png?odnHeight=2000&odnWidth=2000&odnBg=ffffff");
        p("GE003", "Guitarra Eléctrica SG", "Epiphone", "Guitarras Eléctricas", 329990, 7, 1, 0,
          "Cuerpo ligero, acceso fácil a los trastes altos y un tono agresivo.",
          "https://rdmusico.cl/cdn/shop/files/VS6VW_grande.jpg?v=1728309612");
        p("GE004", "Guitarra Eléctrica Telecaster", "Squier", "Guitarras Eléctricas", 229990, 9, 2, 10,
          "Tono brillante y percusivo, la reina del country, indie y rock alternativo.",
          "https://rdmusico.cl/cdn/shop/files/E2BLK.png?v=1752523188&width=1920");
        p("GE005", "Guitarra Eléctrica Semi-hollow", "Epiphone", "Guitarras Eléctricas", 459990, 2, 1, 0,
          "Cuerpo semi-hueco que ofrece una resonancia cálida, perfecta para jazz y blues.",
          "https://factorysound.cl/30431-large_default/V72HFTB.jpg");
        p("BA001", "Bajo Eléctrico 4 Cuerdas", "Squier", "Bajos Eléctricos", 249990, 6, 1, 15,
          "Diseño Precision, tono gordo y contundente para marcar el ritmo.",
          "https://lacasadelmusico.cl/wp-content/uploads/2026/05/SQUIER_3_73e04596-9658-4fa5-bbdf-db5f640195da_600x.png");
        p("BA002", "Bajo Eléctrico Jazz Bass", "Fender", "Bajos Eléctricos", 699990, 1, 1, 0,
          "Mástil rápido y dos cápsulas que permiten una versatilidad tonal increíble.",
          "https://musicworks.cl/wp-content/uploads/2025/09/Fender-Flea-Signature-Jazz-Bass-RW-Roadworn-Shell-Pink-1200x1200-1-e1765725128268.png");
        p("BA003", "Bajo Acústico 4 Cuerdas", "Yamaha", "Bajos Eléctricos", 279990, 4, 1, 0,
          "Ideal para sesiones desenchufadas y práctica en casa sin amplificador.",
          "https://www.dragg.cl/image/cache/data/productos/artiny/QAG-4295/QAG-4295-600x600.png");
        p("BT001", "Batería Acústica 5 piezas", "Pearl", "Baterías", 549990, 2, 1, 0,
          "Set completo con atriles, lista para rockear desde el primer día.",
          "https://factorysound.cl/41763-product_zoom/MP-PDG5254TC-DR.jpg");
        p("BT002", "Batería Electrónica 8 pads", "Roland", "Baterías", 489990, 5, 1, 25,
          "Módulo con cientos de sonidos y pads de malla para una sensación realista.",
          "https://minback.cotzulai.com/promarketgo-products/products/7006009083_01-lg.webp");
        p("BT003", "Caja Snare 14\"", "Pearl", "Baterías", 119990, 8, 2, 0,
          "Caja de acero que ofrece un ataque cortante y gran sensibilidad.",
          "https://www.dragg.cl/image/cache/data/productos/gloria/caja/PVC14%20azul-600x600.png");
        p("BT004", "Platillo Hi-Hat 14\"", "Zildjian", "Baterías", 189990, 10, 2, 0,
          "Sonido definido, ideal para todos los estilos musicales.",
          "https://cdnx.jumpseller.com/sagas-music-shop/image/32591214/HCS14-H-web-main.jpg?1677472802");
        p("BT005", "Platillo Crash 16\"", "Zildjian", "Baterías", 149990, 6, 1, 0,
          "Apertura rápida y decaimiento brillante para acentos potentes.",
          "https://grandmusicsas.com/wp-content/uploads/2025/07/ilh16c_16_i_crash_angle_shot_630x630-500x500.webp");
        p("TC001", "Teclado Digital 61 teclas", "Yamaha", "Teclados y Pianos", 169990, 14, 3, 10,
          "Teclas sensibles al tacto y cientos de voces integradas para aprender.",
          "https://cdnx.jumpseller.com/instruments/image/69119305/thumb/960/960?1761609774");
        p("TC002", "Piano Digital 88 teclas", "Yamaha", "Teclados y Pianos", 499990, 3, 1, 0,
          "Acción de martillo graduado para una experiencia de piano de cola real.",
          "https://gearhub.cl/cdn/shop/files/gearhub_yamaha_p145b_teclado_1.png?v=1736516929&width=1080");
        p("TC003", "Sintetizador 49 teclas", "Arturia", "Teclados y Pianos", 329990, 0, 0, 0,
          "Motor de síntesis analógica virtual para crear bajos y leads.",
          "https://cdnx.jumpseller.com/gorila-music/image/74033422/resize/719/719?1772469375");
        p("TC004", "Teclado MIDI 88 teclas", "M-Audio", "Teclados y Pianos", 219990, 9, 2, 0,
          "Controlador para tu DAW, con teclas semi-pesadas.",
          "https://cdnx.jumpseller.com/audiomarket-pro/image/64644662/resize/2157/2157?1750269021");
        p("AM001", "Amplificador Guitarra 15W", "Fender", "Amplificadores", 109990, 20, 4, 0,
          "Tamaño compacto ideal para practicar en habitación con un gran tono.",
          "https://astrings.co.uk/cdn/shop/products/2313700000_amp_frt_001_nr.png?v=1648127094");
        p("AM002", "Amplificador Guitarra 40W", "Marshall", "Amplificadores", 249990, 8, 2, 20,
          "Potencia suficiente para ensayos y tocatas pequeñas, con distorsión clásica.",
          "https://static.sonovente.com/img/library/alpha/66/66386.png");
        p("AM003", "Amplificador Bajo 100W", "Hartke", "Amplificadores", 319990, 4, 1, 0,
          "Cono de aluminio que brinda un ataque rápido y graves definidos.",
          "https://holocaustomusic.com/cdn/shop/files/HD15_1342bd4b-ad85-4d1b-8210-735c7a2a5e83_1080x.png?v=1756860289");
        p("AM004", "Amplificador Acústico 40W", "Fishman", "Amplificadores", 299990, 5, 1, 0,
          "Respeta el tono natural de tu guitarra acústica e incluye entrada de micrófono.",
          "https://static.sonovente.com/img/library/alpha/92/92456.png");
        p("MI001", "Micrófono Dinámico Cardioide", "Shure", "Micrófonos", 99990, 30, 6, 0,
          "El estándar de la industria para voces en vivo, indestructible.",
          "https://products.shureweb.eu/cdn-cgi/image/width=1380,height=1380,format=auto/shure_product_db/product_images/files/4ec/aad/c6-/original/70140eaceaa2dc539b25f82300ca79b8.webp");
        p("MI002", "Micrófono Dinámico Instrumento", "Shure", "Micrófonos", 95990, 15, 3, 0,
          "Perfecto para amplificadores de guitarra y cajas de batería.",
          "https://studiomusic.cl/cdn/shop/products/shure-beta-56a-microfono-dinamico-de-instrumento-microfonos-dinamicos-shure-363464.webp?v=1660240459&width=1298");
        p("MI003", "Micrófono Condensador", "Audio-Tech.", "Micrófonos", 139990, 7, 1, 15,
          "Captura cada detalle de tu voz o guitarra acústica en el estudio.",
          "https://i5.walmartimages.cl/asr/81cb16af-c682-4e03-9808-c6c6eb9db8dc.01d586fa3214f4cd4166ff13e77afb72.png?odnHeight=612&odnWidth=612&odnBg=FFFFFF");
        p("MI004", "Micrófono USB de Condensador", "Blue", "Micrófonos", 129990, 12, 2, 0,
          "Conecta directamente al PC, excelente para podcasting y streaming.",
          "https://tauretcomputadores.com/images/products/Product_202507151521371013589923.PNG%20PERFIL.webp");
        p("PE001", "Pedal Distorsión", "Boss", "Pedales de Efectos", 69990, 18, 4, 0,
          "El tono naranja clásico que ha definido décadas de rock.",
          "https://cdnx.jumpseller.com/instruments/image/69615034/thumb/960/960?1762982987");
        p("PE002", "Pedal Reverb", "Boss", "Pedales de Efectos", 129990, 9, 2, 30,
          "Añade desde un ambiente sutil hasta texturas espaciales gigantes.",
          "https://images.squarespace-cdn.com/content/v1/5767f5fc6b8f5b316becd639/1484535227259-PKBZQQFU2CT0SM6JDITJ/boss-rv6.png?format=1500w");
        p("PE003", "Pedal Multi-efectos", "Boss", "Pedales de Efectos", 219990, 4, 1, 0,
          "Arsenal de efectos, emuladores de amplificador y looper en uno.",
          "https://cdnx.jumpseller.com/instruments/image/69615094/thumb/719/719?1762983137");
        p("PE004", "Pedal Tuner Cromático", "Boss", "Pedales de Efectos", 89990, 25, 5, 0,
          "Afinación precisa y rápida, indispensable en cualquier pedalboard.",
          "https://www.jpmusical.com/cdn/shop/files/Boss_ChromaticTuner-TU3_InclinedView_800x.png?v=1691437919");
        p("PE005", "Pedal Delay", "MXR", "Pedales de Efectos", 149990, 6, 1, 0,
          "Ecos cálidos y analógicos que se funden con tu tono base.",
          "https://cdn.shopify.com/s/files/1/0370/1873/0628/files/mxrwide_1_1024x1024.png?v=1630103971");
        p("PE006", "Pedal Overdrive", "Ibanez", "Pedales de Efectos", 109990, 11, 2, 15,
          "El verde legendario para empujar tu amplificador a tubos al límite.",
          "https://www.ibanez.com/common/product_artist_file/file/p_region_TS9_en_1.png");
        p("AC001", "Cuerdas Guitarra Eléctrica 09-42", "Ernie Ball", "Accesorios", 8990, 50, 10, 0,
          "Las Super Slinky, brillo y facilidad para estirar las cuerdas.",
          "https://cdnx.jumpseller.com/musicchile/image/57538291/f836113f-78e6-4e5d-98ef-5c0e3c88fb58-open-uri20220519-2507-p3b4ds.png?1755894767");
        p("AC002", "Cuerdas Guitarra Acústica 12-53", "Ernie Ball", "Accesorios", 10990, 45, 9, 0,
          "Bronce fosforado para un tono profundo y resonante.",
          "https://palmmute.cl/wp-content/uploads/2023/01/Cuerdas-Ernie-Ball-Earthwood-80-20-Bronze-11-52.png");
        p("AC003", "Cuerdas Bajo 45-105", "Ernie Ball", "Accesorios", 24990, 30, 6, 0,
          "Durabilidad extrema y un growl inconfundible.",
          "https://prostringschile.cl/cdn/shop/files/P02852.png?v=1726016563");
        p("AC004", "Púas de Guitarra x10 (0.73mm)", "Fender", "Accesorios", 4990, 100, 20, 0,
          "Grosor medio ideal para rasgueo acústico y soleo eléctrico.",
          "https://www.musimaster.com/61511-product_size/caja-de-puas-fender-70-aniversario.jpg");
        p("AC005", "Capotraste Guitarra", "Dunlop", "Accesorios", 15990, 22, 4, 0,
          "Mecanismo de gatillo para cambios rápidos sin desafinar.",
          "https://www.matchmusic.cl/cdn/shop/files/dunlop-cejillo-capo-guitarra-acustica-83cb-trigger-curvado-color-negro.png?v=1779329155&width=500");
        p("AC006", "Afinador de Clip", "Snark", "Accesorios", 12990, 0, 0, 0,
          "Pantalla LED brillante y detección de nota por vibración.",
          "https://cdn11.bigcommerce.com/s-b354d/images/stencil/1280x1280/products/4607/6958/Snark-Tuner-Ireland__74312.1772039520.png?c=2");
        p("AC007", "Cable Instrumento 3m", "D'Addario", "Accesorios", 19990, 35, 7, 20,
          "Transmisión de señal pura sin ruido de interferencia, ideal para casa.",
          "https://cdnx.jumpseller.com/gorila-music/image/69019739/da_pw-gra-10_detail2a_transparent_web.png?1782013301");
        p("AC008", "Cable Instrumento 6m", "D'Addario", "Accesorios", 29990, 28, 6, 0,
          "Libertad de movimiento para el escenario sin pérdida de tono.",
          "https://cl-cenco-pim-resizer.ecomm.cencosud.com/unsafe/adaptive-fit-in/3840x0/filters:quality(75)/prd-cl/product-medias/83a4018b-2bda-4bdb-8093-045bf5eabef8/MKOOSN8G4O/MKOOSN8G4O-1/1732821388155-MKOOSN8G4O-1-1.png");
        p("AC009", "Soporte Guitarra de Piso", "Hercules", "Accesorios", 22990, 14, 3, 0,
          "Sistema Auto-Grip que asegura el instrumento automáticamente.",
          "https://sonikaecuador.com/56280-home_default/soporte-guitarra-hercules-gs432b-plus-3-servicios.jpg");
        p("AC010", "Soporte Guitarra de Pared", "Hercules", "Accesorios", 14990, 40, 8, 0,
          "Exhibe tu guitarra segura y lista para tocar en cualquier momento.",
          "https://www.salaomusical.com/16278-superlarge_default/soporte-de-pared-hercules-gsp38wbkplus-negro-para-guitarra.jpg");
        p("ES001", "Interfaz de Audio 2x2 USB", "Focusrite", "Estudio y Grabación", 159990, 10, 2, 10,
          "Preamplificadores cristalinos para grabar maquetas con calidad profesional.",
          "https://armonicos.cl/1887-thickbox_default/focusrite-scarlett-2i2-3rd-gen.jpg");
        p("ES002", "Auriculares de Estudio", "Audio-Tech.", "Estudio y Grabación", 59990, 16, 3, 0,
          "Respuesta plana para mezclar sin colorear el sonido.",
          "https://www.blupointmusic.cl/wp-content/uploads/2020/12/ath-m50x_04.png");
        p("ES003", "Auriculares de Estudio Pro", "Audio-Tech.", "Estudio y Grabación", 149990, 5, 1, 0,
          "Aislamiento superior y detalle sonoro clínico para masterización.",
          "https://b2811249.assetcdn.net/2811249/wp-content/uploads/2020/12/ath-m50x_01-400x400.png?lossy=1&strip=1&webp=1");
        p("ES004", "Monitor de Estudio 5\"", "Yamaha", "Estudio y Grabación", 189990, 8, 2, 0,
          "El estándar blanco icónico, la verdad absoluta sobre tu mezcla.",
          "https://cdnx.jumpseller.com/instruments/image/71160854/thumb/1079/1079?1766964868");
        p("ES005", "Pop Filter para Micrófono", "Sennheiser", "Estudio y Grabación", 24990, 22, 4, 0,
          "Elimina las consonantes explosivas al grabar voces.",
          "https://edge.rode.com/images/page/395/modules/1439/R%C3%98DE_NT5_SINGLE_WS5_1080x1080.png");
        log.info("Catálogo inicial cargado: {} productos", productos.count());
    }

    private void p(String codigo, String nombre, String marca, String categoria, int precio, int stock,
                   int stockCritico, int descuento, String descripcion, String imagen) {
        Producto p = new Producto();
        p.setCodigo(codigo);
        p.setNombre(nombre);
        p.setMarca(marca);
        p.setCategoria(porNombre.get(categoria));
        p.setPrecio(precio);
        p.setStock(stock);
        p.setStockCritico(stockCritico);
        p.setDescuento(descuento);
        p.setDescripcion(descripcion);
        p.setImagen(imagen);
        productos.save(p);
    }
}
