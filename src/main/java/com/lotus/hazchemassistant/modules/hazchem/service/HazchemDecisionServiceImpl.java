package com.lotus.hazchemassistant.modules.hazchem.service;

import com.lotus.hazchemassistant.common.exception.BizException;
import com.lotus.hazchemassistant.common.result.ResultCode;
import com.lotus.hazchemassistant.modules.hazchem.dto.HazardAnnouncement;
import com.lotus.hazchemassistant.modules.hazchem.dto.HazardCatalogMatch;
import com.lotus.hazchemassistant.modules.hazchem.dto.HazardComponentResult;
import com.lotus.hazchemassistant.modules.hazchem.dto.HazardDecision;
import com.lotus.hazchemassistant.modules.hazchem.dto.MixtureComponentRequest;
import com.lotus.hazchemassistant.modules.hazchem.dto.MixtureSearchRequest;
import com.lotus.hazchemassistant.modules.hazchem.dto.PureSearchRequest;
import com.lotus.hazchemassistant.modules.hazchem.entity.HazardousChemicalCatalog;
import com.lotus.hazchemassistant.modules.hazchem.mapper.HazardousChemicalCatalogMapper;
import com.lotus.hazchemassistant.modules.hazchem.mapper.ImportDangerousChemicalSampleMapper;
import com.lotus.hazchemassistant.modules.hazchem.util.Mixture2828ProductCatalog;
import com.lotus.hazchemassistant.util.HazardousChemicalNameHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class HazchemDecisionServiceImpl implements HazchemDecisionService {

    private static final int MAX_MATCHES = 20;
    private static final int MAX_PRODUCT_TITLE_NAMES = 20;
    private static final Integer DIESEL_CATALOG_SERIAL_NO = 1674;
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;

    private static final String CATALOG_SOURCE = "危险化学品目录（2015版，含2026年第3号公告新增条目）";
    private static final String IMPORT_DECLARATION_SOURCE = "历年进口报关单数据";
    private static final String PURE_FALLBACK_SOURCE = CATALOG_SOURCE + " / " + IMPORT_DECLARATION_SOURCE;
    private static final String MIXTURE_SOURCE = "历年进口报关单数据 / 危险化学品目录";

    private static final String PURE_HIT_CONCLUSION =
            "该商品已被列入《危险化学品目录》，请按照要求规范申报";
    private static final String PURE_MISS_CONCLUSION =
            "未找到相关资料";
    private static final String PURE_DECLARATION_HIT_CONCLUSION =
            "该商品涉危风险较高，请按照要求规范申报。";
    private static final String MIXTURE_HIGH_RISK_CONCLUSION =
            "该商品涉危风险较高，请按照要求规范申报。如对该商品货物属性存在疑问，可委托具有法定资质的检测机构开展危险特性分类鉴别，出具正式的危险特性分类鉴别报告。";
    private static final String MIXTURE_2828_CONCLUSION =
            "该商品名称属于《危险化学品目录》2828项常见商品，《危险化学品目录》序号2828是类属条目，化学品只要满足《危险化学品目录》中序号第2828项闪点判定标准即属于第2828项危险化学品。";
    private static final String MIXTURE_UNKNOWN_CONCLUSION =
            "未在数据库找到相关资料。如对该商品货物属性存在疑问，可委托具有法定资质的检测机构开展危险特性分类鉴别，出具正式危险特性分类鉴别报告";
    private static final String MIXTURE_70_PERCENT_TIP =
            "温馨提示：主要成分均列入《危险化学品目录》的危险化学品，并且主要成分质量比或体积比之和不小于70%的混合物，视其为危险化学品。";
    private static final String EXPANDABLE_POLYSTYRENE_CATALOG_NAME = "聚苯乙烯珠体";
    private static final String EXPANDABLE_POLYSTYRENE_DISPLAY_NAME = "可发性聚苯乙烯珠体";
    private static final String MIXTURE_2828_SOURCE = "《危险化学品目录》序号2828常见商品清单";

    private final HazardousChemicalCatalogMapper catalogMapper;
    private final ImportDangerousChemicalSampleMapper importSampleMapper;

    @Override
    public HazardDecision searchPure(PureSearchRequest request) {
        String rawKeyword = trimToEmpty(request.getKeyword());
        boolean expandablePolystyrene = isExpandablePolystyreneKeyword(rawKeyword);
        String normalizedName = expandablePolystyrene
                ? EXPANDABLE_POLYSTYRENE_CATALOG_NAME
                : normalizeName(rawKeyword);
        String normalizedCasNo = normalizeCasNo(rawKeyword);
        List<HazardousChemicalCatalog> matches = findPureMatches(
                request.getCatalogId(), normalizedName, normalizedCasNo);

        boolean catalogMatched = !matches.isEmpty();
        int declarationSampleCount = catalogMatched
                ? 0
                : importSampleMapper.countByProductName(normalizedName);
        boolean declarationMatched = declarationSampleCount > 0;

        HazardDecision decision = baseDecision("pure", expandablePolystyrene
                ? EXPANDABLE_POLYSTYRENE_DISPLAY_NAME
                : rawKeyword);
        decision.setStatus(catalogMatched || declarationMatched ? "danger" : "unknown");
        decision.setRiskLevel(resolvePureRiskLevel(catalogMatched, declarationMatched));
        decision.setConclusion(resolvePureConclusion(catalogMatched, declarationMatched));
        decision.setSource(catalogMatched ? CATALOG_SOURCE : PURE_FALLBACK_SOURCE);
        decision.setMatchedCatalog(buildPureMatchSummary(matches, declarationSampleCount));
        decision.setDeclarationTips(commonDeclarationTips(false));
        decision.setAnnouncements(commonAnnouncements());

        if (catalogMatched) {
            HazardousChemicalCatalog first = matches.get(0);
            String chemicalName = pureCatalogChemicalName(first);
            if (expandablePolystyrene) {
                decision.setTitle(EXPANDABLE_POLYSTYRENE_DISPLAY_NAME);
            } else if (StringUtils.hasText(chemicalName)) {
                decision.setTitle(HazardousChemicalNameHelper.toDisplayName(chemicalName));
            }
            decision.setCasNo(first.getCasNo());
            decision.setHsCode(first.getHscode());
            HazardCatalogMatch catalogMatch = mapCatalogMatch(first);
            catalogMatch.setChemicalName(chemicalName);
            decision.setCatalogMatch(catalogMatch);
        }
        return decision;
    }

    @Override
    public List<HazardCatalogMatch> suggestPureCatalog(String keyword) {
        String normalizedKeyword = normalizeName(keyword);
        if (!isChineseOnlyKeyword(normalizedKeyword)) {
            return List.of();
        }
        return mapCatalogMatches(catalogMapper.findChineseNameOrAliasContains(normalizedKeyword));
    }

    private List<HazardousChemicalCatalog> findPureMatches(Long catalogId,
                                                            String normalizedName,
                                                            String normalizedCasNo) {
        if (catalogId != null) {
            HazardousChemicalCatalog selectedRecord = catalogMapper.selectById(catalogId);
            if (selectedRecord == null) {
                throw new BizException(ResultCode.NOT_FOUND.getCode(), "所选危险化学品目录记录不存在");
            }
            return List.of(selectedRecord);
        }
        return catalogMapper.findExactMatches(normalizedName, normalizedCasNo, MAX_MATCHES);
    }

    private boolean isExpandablePolystyreneKeyword(String value) {
        String normalized = normalizeName(value);
        if (!StringUtils.hasText(normalized)) {
            return false;
        }
        return "EPS".equalsIgnoreCase(normalized)
                || (normalized.contains("可发") && normalized.contains("聚苯乙烯"));
    }

    private boolean isChineseOnlyKeyword(String value) {
        return StringUtils.hasText(value)
                && value.codePoints().allMatch(codePoint ->
                Character.UnicodeScript.of(codePoint) == Character.UnicodeScript.HAN);
    }

    private String resolvePureRiskLevel(boolean catalogMatched, boolean declarationMatched) {
        if (catalogMatched) {
            return "已列入目录";
        }
        return declarationMatched ? "涉危风险较高" : "未命中数据库";
    }

    private String resolvePureConclusion(boolean catalogMatched, boolean declarationMatched) {
        if (catalogMatched) {
            return PURE_HIT_CONCLUSION;
        }
        return declarationMatched ? PURE_DECLARATION_HIT_CONCLUSION : PURE_MISS_CONCLUSION;
    }

    private String buildPureMatchSummary(List<HazardousChemicalCatalog> matches, int declarationSampleCount) {
        if (!matches.isEmpty()) {
            return buildCatalogSummary(matches, this::pureCatalogChemicalName);
        }
        if (declarationSampleCount > 0) {
            return "未命中《危险化学品目录》；商品名称命中历年进口报关单数据"
                    + declarationSampleCount + "条";
        }
        return "未命中《危险化学品目录》及历年进口报关单数据";
    }

    @Override
    public HazardDecision searchMixture(MixtureSearchRequest request) {
        String productName = trimToEmpty(request.getProductName());
        String normalizedProductName = normalizeName(productName);
        List<HazardousChemicalCatalog> productCatalogMatches = catalogMapper.findByExactStandardName(
                normalizedProductName, MAX_MATCHES);
        if (!productCatalogMatches.isEmpty()) {
            return buildMixtureCatalogHitDecision(productName, productCatalogMatches);
        }

        // 2828 是目录类属条目。清单命中优先于报关单和成分判定，避免被较低优先级覆盖。
        Optional<Mixture2828ProductCatalog.Product> common2828Product =
                Mixture2828ProductCatalog.findByNormalizedName(normalizedProductName);
        if (common2828Product.isPresent()) {
            return buildMixture2828Decision(common2828Product.get());
        }

        List<MixtureComponentRequest> components = normalizeComponents(request.getComponents());
        int declarationSampleCount = importSampleMapper.countByProductName(normalizedProductName);
        boolean productMatched = declarationSampleCount > 0;
        List<String> productNames = productMatched
                ? importSampleMapper.findDistinctProductNamesByProductNameOrHsCode(
                        normalizedProductName, null, MAX_PRODUCT_TITLE_NAMES)
                : List.of();

        List<HazardComponentResult> componentResults = new ArrayList<>();
        int componentMatchedCount = 0;
        for (MixtureComponentRequest component : components) {
            List<HazardousChemicalCatalog> matches = findComponentMatches(component);
            boolean matched = !matches.isEmpty();
            if (matched) {
                componentMatchedCount++;
            }
            componentResults.add(buildComponentResult(component, matches));
        }

        boolean componentMatched = componentMatchedCount > 0;
        boolean highRisk = productMatched || componentMatched;

        HazardDecision decision = baseDecision("mixture", resolveMixtureTitle(productName, productNames));
        decision.setStatus(highRisk ? "danger" : "unknown");
        decision.setRiskLevel(highRisk ? "涉危风险较高" : "未命中数据库");
        decision.setConclusion(highRisk ? MIXTURE_HIGH_RISK_CONCLUSION : MIXTURE_UNKNOWN_CONCLUSION);
        decision.setSource(MIXTURE_SOURCE);
        decision.setMatchedCatalog(buildMixtureSummary(
                productMatched, declarationSampleCount, componentMatchedCount, components.size(), componentResults));
        decision.setComponents(componentResults);
        decision.setDeclarationTips(commonDeclarationTips(true));
        decision.setAnnouncements(commonAnnouncements());
        return decision;
    }

    private HazardDecision buildMixture2828Decision(Mixture2828ProductCatalog.Product product) {
        HazardDecision decision = baseDecision("mixture", product.name());
        decision.setStatus("warning");
        decision.setRiskLevel("第2828项常见商品");
        decision.setConclusion(MIXTURE_2828_CONCLUSION);
        decision.setSource(MIXTURE_2828_SOURCE);
        decision.setMatchedCatalog(build2828Summary(product));
        decision.setCatalogMatch(build2828CatalogMatch(product));
        decision.setDeclarationTips(commonDeclarationTips(false));
        decision.setAnnouncements(commonAnnouncements());
        return decision;
    }

    private String build2828Summary(Mixture2828ProductCatalog.Product product) {
        StringBuilder summary = new StringBuilder(MIXTURE_2828_SOURCE)
                .append("：").append(product.name());
        if (StringUtils.hasText(product.aliases())) {
            summary.append("（别名：").append(product.aliases()).append("）");
        }
        summary.append("；序号2828为类属条目，需按闪点判定标准进一步确认");
        return summary.toString();
    }

    private HazardCatalogMatch build2828CatalogMatch(Mixture2828ProductCatalog.Product product) {
        HazardCatalogMatch match = new HazardCatalogMatch();
        match.setSerialNo(2828);
        match.setChemicalName(product.name());
        match.setChemicalAlias(product.aliases());
        match.setRemark("序号2828为类属条目，化学品需满足该条目闪点判定标准");
        return match;
    }

    private HazardDecision buildMixtureCatalogHitDecision(
            String productName, List<HazardousChemicalCatalog> matches) {
        HazardousChemicalCatalog first = matches.get(0);
        String title = StringUtils.hasText(first.getChemicalName())
                ? HazardousChemicalNameHelper.toDisplayName(first.getChemicalName())
                : productName;

        HazardDecision decision = baseDecision("mixture", title);
        decision.setStatus("danger");
        decision.setRiskLevel("已列入目录");
        decision.setConclusion(PURE_HIT_CONCLUSION);
        decision.setSource(CATALOG_SOURCE);
        decision.setMatchedCatalog(buildCatalogSummary(matches));
        decision.setCatalogMatch(mapCatalogMatch(first));
        decision.setCasNo(first.getCasNo());
        decision.setHsCode(first.getHscode());
        decision.setDeclarationTips(commonDeclarationTips(false));
        decision.setAnnouncements(commonAnnouncements());
        return decision;
    }

    private String resolveMixtureTitle(String productName, List<String> productNames) {
        String joinedNames = productNames.stream()
                .filter(StringUtils::hasText)
                .collect(Collectors.joining("，"));
        if (StringUtils.hasText(joinedNames)) {
            return joinedNames;
        }
        return productName;
    }

    private HazardDecision baseDecision(String type, String title) {
        HazardDecision decision = new HazardDecision();
        decision.setId(type + "-" + UUID.randomUUID());
        decision.setType(type);
        decision.setTitle(title);
        decision.setQueryTime(LocalDateTime.now().format(DATE_TIME_FORMATTER));
        decision.setUpdatedAt(LocalDate.now().format(DATE_FORMATTER));
        return decision;
    }

    private List<MixtureComponentRequest> normalizeComponents(List<MixtureComponentRequest> components) {
        if (components == null) {
            throw new BizException(ResultCode.VALIDATE_FAILED.getCode(), "请至少填写一个主要成分");
        }
        List<MixtureComponentRequest> normalized = components.stream()
                .filter(this::hasComponentInput)
                .limit(6)
                .collect(Collectors.toList());
        if (normalized.isEmpty()) {
            throw new BizException(ResultCode.VALIDATE_FAILED.getCode(), "请至少填写一个主要成分正式学名或CAS号");
        }
        return normalized;
    }

    private boolean hasComponentInput(MixtureComponentRequest component) {
        return component != null
                && (StringUtils.hasText(component.getName()) || StringUtils.hasText(component.getCasNo()));
    }

    private List<HazardousChemicalCatalog> findComponentMatches(MixtureComponentRequest component) {
        String normalizedName = isExpandablePolystyreneKeyword(component.getName())
                ? EXPANDABLE_POLYSTYRENE_CATALOG_NAME
                : normalizeName(component.getName());
        String normalizedCasNo = normalizeCasNo(component.getCasNo());
        return catalogMapper.findExactMatches(normalizedName, normalizedCasNo, MAX_MATCHES);
    }

    private HazardComponentResult buildComponentResult(MixtureComponentRequest component,
                                                       List<HazardousChemicalCatalog> matches) {
        boolean matched = !matches.isEmpty();
        HazardComponentResult result = new HazardComponentResult();
        result.setName(resolveComponentName(component, matches));
        result.setCasNo(resolveComponentCasNo(component, matches));
        result.setContentPercent(component.getContentPercent());
        result.setStatusLabel(matched ? "已列入目录" : "未命中目录");
        result.setStatusType(matched ? "orange" : "blue");
        result.setMatchedCatalog(matched ? buildCatalogSummary(matches) : "未命中《危险化学品目录》");
        result.setCatalogMatches(mapCatalogMatches(matches));
        return result;
    }

    private List<HazardCatalogMatch> mapCatalogMatches(List<HazardousChemicalCatalog> matches) {
        return matches.stream()
                .map(this::mapCatalogMatch)
                .collect(Collectors.toList());
    }

    private HazardCatalogMatch mapCatalogMatch(HazardousChemicalCatalog record) {
        HazardCatalogMatch match = new HazardCatalogMatch();
        match.setId(record.getId());
        match.setSerialNo(record.getSerialNo());
        match.setChemicalName(record.getChemicalName());
        match.setChemicalAlias(record.getChemicalAlias());
        match.setCasNo(record.getCasNo());
        match.setHsCode(record.getHscode());
        match.setRemark(record.getRemark());
        return match;
    }

    private String pureCatalogChemicalName(HazardousChemicalCatalog record) {
        return DIESEL_CATALOG_SERIAL_NO.equals(record.getSerialNo()) ? "柴油" : record.getChemicalName();
    }

    private String resolveComponentName(MixtureComponentRequest component, List<HazardousChemicalCatalog> matches) {
        if (!matches.isEmpty() && isExpandablePolystyreneKeyword(component.getName())) {
            return EXPANDABLE_POLYSTYRENE_DISPLAY_NAME;
        }
        if (!matches.isEmpty() && StringUtils.hasText(matches.get(0).getChemicalName())) {
            return HazardousChemicalNameHelper.toDisplayName(matches.get(0).getChemicalName());
        }
        if (StringUtils.hasText(component.getName())) {
            return component.getName().trim();
        }
        return "未填写成分名";
    }

    private String resolveComponentCasNo(MixtureComponentRequest component, List<HazardousChemicalCatalog> matches) {
        if (StringUtils.hasText(component.getCasNo())) {
            return component.getCasNo().trim();
        }
        if (!matches.isEmpty() && StringUtils.hasText(matches.get(0).getCasNo())) {
            return matches.get(0).getCasNo();
        }
        return null;
    }

    private String buildCatalogSummary(List<HazardousChemicalCatalog> matches) {
        return buildCatalogSummary(matches, HazardousChemicalCatalog::getChemicalName);
    }

    private String buildCatalogSummary(List<HazardousChemicalCatalog> matches,
                                       Function<HazardousChemicalCatalog, String> chemicalName) {
        String summary = matches.stream()
                .limit(3)
                .map(record -> formatCatalogRecord(record, chemicalName.apply(record)))
                .collect(Collectors.joining("；"));
        if (matches.size() > 3) {
            summary += "；等" + matches.size() + "项";
        }
        return summary;
    }

    private String formatCatalogRecord(HazardousChemicalCatalog record, String chemicalName) {
        StringBuilder builder = new StringBuilder();
        builder.append("目录序号").append(record.getSerialNo()).append("：").append(chemicalName);
        if (StringUtils.hasText(record.getCasNo())) {
            builder.append("（CAS：").append(record.getCasNo()).append("）");
        }
        if (StringUtils.hasText(record.getRemark())) {
            builder.append("[").append(record.getRemark()).append("]");
        }
        return builder.toString();
    }

    private String buildMixtureSummary(boolean productMatched,
                                       int declarationSampleCount,
                                       int componentMatchedCount,
                                       int componentCount,
                                       List<HazardComponentResult> componentResults) {
        List<String> parts = new ArrayList<>();
        if (productMatched) {
            parts.add("主商品名称命中历年进口报关单数据" + declarationSampleCount + "条");
        } else {
            parts.add("主商品名称未命中历年进口报关单数据");
        }

        if (componentMatchedCount > 0) {
            parts.add("主要成分" + componentMatchedCount + "/" + componentCount + "项命中《危险化学品目录》");
        } else {
            parts.add("主要成分未命中《危险化学品目录》");
        }

        BigDecimal listedTotalPercent = componentResults.stream()
                .filter(item -> "已列入目录".equals(item.getStatusLabel()))
                .map(HazardComponentResult::getContentPercent)
                .filter(value -> value != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        boolean allListed = componentCount > 0 && componentMatchedCount == componentCount;
        if (allListed && listedTotalPercent.compareTo(new BigDecimal("70")) >= 0) {
            parts.add("已满足主要成分均列入目录且含量合计不小于70%的提示规则");
        }

        return String.join("；", parts);
    }

    private List<String> commonDeclarationTips(boolean mixture) {
        if (mixture) {
            return List.of(MIXTURE_70_PERCENT_TIP);
        }

        List<String> tips = new ArrayList<>();
        tips.add("海关总署2020年第129号公告要求，进出口危险化学品及其包装应按规定接受海关检验监管；进口申报时应关注企业符合性声明、中文危险公示标签、中文安全数据单等材料要求。");
        return tips;
    }

    private List<HazardAnnouncement> commonAnnouncements() {
        return List.of(
                new HazardAnnouncement(
                        "海关总署公告2020年第129号 - 关于进出口危险化学品及其包装检验监管有关问题的公告",
                        "海关总署",
                        "/hazchem/announcements/2020-129/file"
                ),
                new HazardAnnouncement(
                        "海关总署公告2023年第29号 - 关于进一步加强进口危险化学品检验监管的公告",
                        "海关总署",
                        "/hazchem/announcements/2023-29/file"
                )
        );
    }

    private String normalizeName(String value) {
        String text = trimToEmpty(value);
        if (!StringUtils.hasText(text)) {
            return null;
        }
        return Normalizer.normalize(text, Normalizer.Form.NFKC)
                .replaceAll("\\s+", "");
    }

    private String normalizeCasNo(String value) {
        String text = trimToEmpty(value);
        if (!StringUtils.hasText(text)) {
            return null;
        }
        String normalized = Normalizer.normalize(text, Normalizer.Form.NFKC)
                .toUpperCase(Locale.ROOT)
                .replace("CASNO.", "")
                .replace("CASNO", "")
                .replace("CAS:", "")
                .replace("CAS：", "")
                .replace("CAS", "")
                .replaceAll("\\s+", "");
        if (!normalized.matches("\\d{2,7}-\\d{2}-\\d")) {
            return null;
        }
        return normalized;
    }

    private String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }
}
