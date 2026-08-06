package com.lotus.hazchemassistant.modules.hazchem.util;

import org.springframework.util.StringUtils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * 2828 项常见商品清单。清单是随应用发布的标准数据，名称和别名均按规范化后的完整文本精确匹配。
 */
public final class Mixture2828ProductCatalog {

    private static final String RESOURCE = "hazchem/mixture-2828-common-products.tsv";
    private static final Map<String, Product> PRODUCTS = loadProducts();

    private Mixture2828ProductCatalog() {
    }

    public static Optional<Product> findByNormalizedName(String normalizedName) {
        if (!StringUtils.hasText(normalizedName)) {
            return Optional.empty();
        }
        return Optional.ofNullable(PRODUCTS.get(normalizedName));
    }

    public static String normalize(String value) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        return Normalizer.normalize(value.trim(), Normalizer.Form.NFKC)
                .replaceAll("\\s+", "");
    }

    private static Map<String, Product> loadProducts() {
        InputStream input = Mixture2828ProductCatalog.class.getClassLoader().getResourceAsStream(RESOURCE);
        if (input == null) {
            throw new IllegalStateException("缺少2828项常见商品清单资源：" + RESOURCE);
        }

        Map<String, Product> products = new LinkedHashMap<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                int separator = line.indexOf('\t');
                if (separator <= 0) {
                    throw new IllegalStateException("2828项常见商品清单格式错误，第" + lineNumber + "行");
                }

                String name = line.substring(0, separator).trim();
                String aliases = line.substring(separator + 1).trim();
                Product product = new Product(name, aliases);
                register(products, name, product);
                if (StringUtils.hasText(aliases)) {
                    for (String alias : aliases.split(";")) {
                        register(products, alias, product);
                    }
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException("读取2828项常见商品清单失败", ex);
        }
        return Map.copyOf(products);
    }

    private static void register(Map<String, Product> products, String value, Product product) {
        String normalized = normalize(value);
        if (!StringUtils.hasText(normalized)) {
            return;
        }
        Product previous = products.putIfAbsent(normalized, product);
        if (previous != null && !previous.equals(product)) {
            throw new IllegalStateException("2828项常见商品名称或别名重复：" + value);
        }
    }

    public record Product(String name, String aliases) {
    }
}
