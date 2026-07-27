package com.lotus.hazchemassistant.modules.searchstats.service;

import com.lotus.hazchemassistant.modules.hazchem.dto.HazardComponentResult;
import com.lotus.hazchemassistant.modules.hazchem.dto.HazardDecision;
import com.lotus.hazchemassistant.modules.hazchem.dto.MixtureComponentRequest;
import com.lotus.hazchemassistant.modules.hazchem.dto.MixtureSearchRequest;
import com.lotus.hazchemassistant.modules.hazchem.dto.PureSearchRequest;
import com.lotus.hazchemassistant.modules.searchstats.entity.SearchQueryComponent;
import com.lotus.hazchemassistant.modules.searchstats.entity.SearchQueryRecord;
import com.lotus.hazchemassistant.modules.searchstats.mapper.SearchQueryComponentMapper;
import com.lotus.hazchemassistant.modules.searchstats.mapper.SearchQueryRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SearchQueryRecordingServiceImpl implements SearchQueryRecordingService {

    private static final String SOURCE_MINIPROGRAM = "MINIPROGRAM";

    private final SearchQueryRecordMapper recordMapper;
    private final SearchQueryComponentMapper componentMapper;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void recordPure(PureSearchRequest request, HazardDecision decision) {
        String queryText = request.getKeyword().strip();
        String normalizedQueryText = normalizeText(queryText);
        SearchQueryRecord record = baseRecord(decision);
        record.setQueryType("pure");
        record.setQueryText(queryText);
        record.setNormalizedQueryText(normalizedQueryText);
        record.setSearchKeyHash(sha256("pure|" + normalizedQueryText));
        record.setComponentCount(0);
        recordMapper.insert(record);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void recordMixture(MixtureSearchRequest request, HazardDecision decision) {
        String productName = request.getProductName().strip();
        String normalizedProductName = normalizeText(productName);
        List<MixtureComponentRequest> components = request.getComponents().stream()
                .filter(this::hasComponentInput)
                .limit(6)
                .toList();
        List<ComponentSnapshot> snapshots = buildSnapshots(components, decision.getComponents());
        String combinationSummary = snapshots.stream()
                .map(ComponentSnapshot::displayText)
                .collect(Collectors.joining(" + "));
        String combinationKey = snapshots.stream()
                .map(ComponentSnapshot::normalizedKey)
                .sorted()
                .collect(Collectors.joining("|"));

        SearchQueryRecord record = baseRecord(decision);
        record.setQueryType("mixture");
        record.setQueryText(productName);
        record.setNormalizedQueryText(normalizedProductName);
        record.setProductName(productName);
        record.setCombinationSummary(combinationSummary);
        record.setCombinationKey(combinationKey);
        record.setSearchKeyHash(sha256("mixture|" + normalizedProductName + "|" + combinationKey));
        record.setComponentCount(snapshots.size());
        recordMapper.insert(record);

        for (int index = 0; index < snapshots.size(); index++) {
            ComponentSnapshot snapshot = snapshots.get(index);
            SearchQueryComponent component = new SearchQueryComponent();
            component.setSearchRecordId(record.getId());
            component.setSortNo(index + 1);
            component.setComponentName(snapshot.name());
            component.setCasNo(snapshot.casNo());
            component.setContentPercent(snapshot.contentPercent());
            component.setNormalizedKey(snapshot.normalizedKey());
            component.setMatched(snapshot.matched());
            component.setStatusLabel(snapshot.statusLabel());
            componentMapper.insert(component);
        }
    }

    private SearchQueryRecord baseRecord(HazardDecision decision) {
        SearchQueryRecord record = new SearchQueryRecord();
        record.setResultId(decision.getId());
        record.setResultTitle(limit(decision.getTitle(), 1000));
        record.setResultStatus(decision.getStatus());
        record.setRiskLevel(limit(decision.getRiskLevel(), 64));
        record.setMatchedSummary(decision.getMatchedCatalog());
        record.setSource(SOURCE_MINIPROGRAM);
        return record;
    }

    private List<ComponentSnapshot> buildSnapshots(List<MixtureComponentRequest> requests,
                                                   List<HazardComponentResult> results) {
        List<ComponentSnapshot> snapshots = new ArrayList<>();
        for (int index = 0; index < requests.size(); index++) {
            MixtureComponentRequest request = requests.get(index);
            HazardComponentResult result = results != null && index < results.size() ? results.get(index) : null;
            String name = trimToNull(request.getName());
            String casNo = trimToNull(request.getCasNo());
            BigDecimal contentPercent = request.getContentPercent();
            String normalizedKey = normalizeText(name) + "#" + normalizeText(casNo) + "#"
                    + normalizePercent(contentPercent);
            boolean matched = result != null && "已列入目录".equals(result.getStatusLabel());
            snapshots.add(new ComponentSnapshot(
                    name, casNo, contentPercent, normalizedKey, matched,
                    result == null ? null : result.getStatusLabel()));
        }
        return snapshots;
    }

    private boolean hasComponentInput(MixtureComponentRequest component) {
        return component != null
                && (StringUtils.hasText(component.getName()) || StringUtils.hasText(component.getCasNo()));
    }

    private String normalizeText(String value) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        return Normalizer.normalize(value, Normalizer.Form.NFKC)
                .strip()
                .replaceAll("\s+", "")
                .toLowerCase(Locale.ROOT);
    }

    private String normalizePercent(BigDecimal value) {
        if (value == null) {
            return "";
        }
        return value.stripTrailingZeros().toPlainString();
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.strip() : null;
    }

    private String limit(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("当前运行环境不支持SHA-256", e);
        }
    }

    private record ComponentSnapshot(String name, String casNo, BigDecimal contentPercent,
                                     String normalizedKey, boolean matched, String statusLabel) {
        private String displayText() {
            List<String> details = new ArrayList<>();
            if (StringUtils.hasText(name) && StringUtils.hasText(casNo)) {
                details.add("CAS：" + casNo);
            }
            if (contentPercent != null) {
                details.add(contentPercent.stripTrailingZeros().toPlainString() + "%");
            }
            String label = StringUtils.hasText(name) ? name : casNo;
            return details.isEmpty() ? label : label + "（" + String.join("，", details) + "）";
        }
    }
}
