package com.chookShorts.chookRmot.domain.service;


import com.chookShorts.chookRmot.domain.dto.NewsItem;
import com.chookShorts.chookRmot.domain.dto.TransferShortsRequest;
import com.chookShorts.chookRmot.domain.dto.TransferShortsResponse;
import com.chookShorts.chookRmot.domain.util.SrtBuilder;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class TransferShortsService {

    private final SourceTrustPolicy trustPolicy = new SourceTrustPolicy();

    private enum Status { DONE, CLOSE, RUMOUR }

    // 확정(오피셜) 시그널
    private static final List<String> DONE_KEYWORDS = List.of(
            "official", "confirmed", "announcement", "announce", "signs", "signed",
            "contract", "deal completed", "here we go", "medical completed", "completed medical",
            "공식", "공식발표", "발표", "입단", "영입", "합류", "계약", "계약체결", "완료", "확정",
            "메디컬 통과", "메디컬 완료", "메디컬테스트 통과", "오피셜"
    );

    // 임박(거의 됨) 시그널
    private static final List<String> CLOSE_KEYWORDS = List.of(
            "close", "close to", "closing in", "advanced talks", "agreed", "agreement",
            "deal close", "final stages", "almost", "imminent",
            "임박", "유력", "사실상", "거의", "막바지", "마무리 단계", "최종", "협상", "합의",
            "메디컬만", "메디컬 남아", "메디컬만 남"
    );

    // 루머(관심/접촉) 시그널
    private static final List<String> RUMOUR_KEYWORDS = List.of(
            "rumour", "rumor", "linked", "interested", "interest", "target", "monitoring", "considering",
            "관심", "노린", "링크", "접촉", "타진", "검토", "가능성", "제안", "제의", "후보", "노림"
    );

    // 부정/반박 시그널(오피셜/임박을 깎음)
    private static final List<String> NEGATION_KEYWORDS = List.of(
            "not", "no", "deny", "denies", "denied", "rejected", "collapse", "collapsed", "unlikely",
            "아니다", "부인", "반박", "오보", "무산", "철회", "불발", "가능성 낮", "난항"
    );


    // 제목에서 "A -> B" / "A → B" / "A to B" 같은 형태를 대충 뽑기
    private static final Pattern PLAYER_TO_CLUB =
            Pattern.compile("(.+?)\\s*(?:to|→|->)\\s*(.+)", Pattern.CASE_INSENSITIVE);

    public TransferShortsResponse generate(TransferShortsRequest request) {
        List<NewsItem> items = request.items();

        // 1) 점수화 + 정렬
        List<ScoredItem> scored = items.stream()
                .map(i -> new ScoredItem(i, score(i)))
                .sorted(Comparator.comparingInt(ScoredItem::score).reversed())
                .toList();

        // 2) DONE / CLOSE / RUMOUR 선정 (중복 title 방지)
        Pick done   = pickByStatus(scored, Status.DONE, Set.of());
        Pick close  = pickByStatus(scored, Status.CLOSE, done.usedTitles);
        Pick rumour = pickByStatus(scored, Status.RUMOUR, close.usedTitles);

        // 3) Beat 생성 (축알못 기본 드립)
        var beats = new ArrayList<TransferShortsResponse.Beat>();
        beats.add(toBeat("DONE",  "축피셜 떴다 ", summarizeLine2(done.item),  done.item.sourceName(),  done.item.url()));
        beats.add(toBeat("CLOSE", "이쯤이면 짐 쌌다 ", summarizeLine2(close.item), close.item.sourceName(), close.item.url()));
        beats.add(toBeat("RUMOUR","이건 아직 썰 ", "추가 확인 필요 (축알못은 거리둠)", rumour.item.sourceName(), rumour.item.url()));

        // 4) 훅/제목 오버라이드 (B옵션)
        String defaultHook = "축알못도 두 눈 의심함";
        String defaultTitle = "축알못: 오늘 이적시장";

        String hook = (request.overrideHook() != null && !request.overrideHook().isBlank())
                ? request.overrideHook().trim()
                : defaultHook;

        String title = (request.overrideTitle() != null && !request.overrideTitle().isBlank())
                ? request.overrideTitle().trim()
                : defaultTitle;

        // 5) 대본/자막 생성
        List<String> scriptLines = buildScriptLines(hook, beats);
        String script = String.join(" ", scriptLines);

        // 25초 기준, 라인당 ~1.25초 느낌 (나중에 너 취향대로 조절)
        String srt = SrtBuilder.autoFromLines(scriptLines, 0.0, 1.25);

        return new TransferShortsResponse(25, title, hook, beats, script, srt);
    }

    // B옵션: 초안에서 훅/제목만 바꿔서 script/srt 재생성
    public TransferShortsResponse rerender(TransferShortsResponse base, String overrideHook, String overrideTitle) {
        String hook = (overrideHook != null && !overrideHook.isBlank()) ? overrideHook.trim() : base.hook();
        String title = (overrideTitle != null && !overrideTitle.isBlank()) ? overrideTitle.trim() : base.title();

        var beats = base.beats();
        List<String> scriptLines = buildScriptLines(hook, beats);
        String script = String.join(" ", scriptLines);
        String srt = SrtBuilder.autoFromLines(scriptLines, 0.0, 1.25);

        return new TransferShortsResponse(
                base.videoSeconds(),
                title,
                hook,
                beats,
                script,
                srt
        );
    }

    private TransferShortsResponse.Beat toBeat(String badge, String line1, String line2, String sourceName, String sourceUrl) {
        return new TransferShortsResponse.Beat(badge, line1, line2, sourceName, sourceUrl);
    }

    private List<String> buildScriptLines(String hook, List<TransferShortsResponse.Beat> beats) {
        List<String> lines = new ArrayList<>();
        lines.add(hook + ".");
        lines.add("오늘 이적시장 3줄 요약 간다.");

        for (var b : beats) {
            // 화면 하단에 Source를 박는 걸 추천: TTS는 짧게만
            lines.add(b.line1());
            lines.add(b.line2() + ".");
            lines.add("출처는 " + shortenSource(b.sourceName()) + ".");
        }

        lines.add("루머는 루머다. 축알못은 단정 안 한다.");
        lines.add("끝.");
        return lines;
    }

    private String shortenSource(String source) {
        if (source == null || source.isBlank()) return "확인된 매체";
        String s = source.trim();
        return s.length() > 18 ? s.substring(0, 18) : s;
    }

    private String summarizeLine2(NewsItem item) {
        String t = item.title() == null ? "" : item.title();

        Matcher m = PLAYER_TO_CLUB.matcher(t);
        if (m.find()) {
            String a = clean(m.group(1));
            String b = clean(m.group(2));
            return limit(a, 18) + " → " + limit(b, 18);
        }
        return limit(clean(t), 28);
    }

    private String clean(String s) {
        if (s == null) return "";
        return s.replaceAll("\\s+", " ").trim();
    }

    private String limit(String s, int max) {
        if (s == null) return "";
        if (s.length() <= max) return s;
        return s.substring(0, max - 1) + "…";
    }

    private int score(NewsItem item) {
        SourceTrustPolicy.Tier tier = trustPolicy.tierOf(item.sourceName());
        int base = switch (tier) {
            case A -> 100;
            case B -> 70;
            case C -> 40;
        };

        Status status = detectStatus(item);
        base += switch (status) {
            case DONE -> 30;
            case CLOSE -> 15;
            case RUMOUR -> 0;
        };

        String t = normalize(item.title() == null ? "" : item.title());
        if (t.contains("here we go")) base += 10;
        if (t.contains("exclusive") || t.contains("단독")) base += 8;

        String text = normalize(
                (item.title() == null ? "" : item.title()) + " " +
                        (item.summary() == null ? "" : item.summary())
        );
        if (containsAny(text, NEGATION_KEYWORDS)) base -= 10;


        return base;
    }



    private Pick pickAny(List<ScoredItem> scored, Set<String> usedTitles) {
        Set<String> used = new HashSet<>(usedTitles);
        for (ScoredItem s : scored) {
            if (!used.contains(s.item.title())) {
                used.add(s.item.title());
                return new Pick(s.item, used);
            }
        }
        NewsItem first = scored.isEmpty()
                ? new NewsItem("No items", "Unknown", "about:blank", null,null)
                : scored.get(0).item;
        used.add(first.title());
        return new Pick(first, used);
    }
    private Status detectStatus(NewsItem item) {
        String text = normalize(
                (item.title() == null ? "" : item.title()) + " " +
                        (item.summary() == null ? "" : item.summary())
        );


        boolean neg = containsAny(text, NEGATION_KEYWORDS);

        // DONE 우선 (단, 강한 부정이면 한 단계 내림)
        if (containsAny(text, DONE_KEYWORDS)) {
            return neg ? Status.CLOSE : Status.DONE;
        }

        // CLOSE (단, 부정이면 루머로)
        if (containsAny(text, CLOSE_KEYWORDS)) {
            return neg ? Status.RUMOUR : Status.CLOSE;
        }

        // RUMOUR
        if (containsAny(text, RUMOUR_KEYWORDS)) {
            return Status.RUMOUR;
        }

        // 아무 신호 없으면 루머 취급
        return Status.RUMOUR;
    }

    private String normalize(String s) {
        if (s == null) return "";
        return s.toLowerCase().replaceAll("\\s+", " ").trim();
    }

    private boolean containsAny(String text, List<String> keywords) {
        for (String k : keywords) {
            if (text.contains(k)) return true;
        }
        return false;
    }
    private Pick pickByStatus(List<ScoredItem> scored, Status want, Set<String> usedTitles) {
        Set<String> used = new HashSet<>(usedTitles);

        // 1) 원하는 상태(want)에서 점수 높은 순으로 하나 고르기
        for (ScoredItem s : scored) {
            String title = s.item.title();
            if (title == null || title.isBlank()) continue;
            if (used.contains(title)) continue;

            if (detectStatus(s.item) == want) {
                used.add(title);
                return new Pick(s.item, used);
            }
        }

        // 2) 원하는 상태가 없으면 fallback으로 채우기
        Status fallback = switch (want) {
            case DONE -> Status.CLOSE;   // DONE 없으면 CLOSE라도
            case CLOSE -> Status.RUMOUR; // CLOSE 없으면 RUMOUR라도
            case RUMOUR -> Status.RUMOUR;
        };

        for (ScoredItem s : scored) {
            String title = s.item.title();
            if (title == null || title.isBlank()) continue;
            if (used.contains(title)) continue;

            if (detectStatus(s.item) == fallback) {
                used.add(title);
                return new Pick(s.item, used);
            }
        }

        // 3) 그래도 없으면 아무거나
        return pickAny(scored, used);
    }

    private record ScoredItem(NewsItem item, int score) {}
    private record Pick(NewsItem item, Set<String> usedTitles) {}
}