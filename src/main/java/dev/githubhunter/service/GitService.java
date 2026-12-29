
package dev.githubhunter.service;

import dev.githubhunter.dto.github.Commit;
import dev.githubhunter.dto.github.CommitDetail;
import dev.githubhunter.dto.github.CommitStats;
import dev.githubhunter.dto.growth.Level;
import dev.githubhunter.dto.stats.DayStat;
import dev.githubhunter.dto.stats.TodayStats;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

// 1. GitHub API 조회 및 경험치 계산을 담당하는 서비스
@Service
public class GitService {

    // 2. GitHub API에 HTTP 요청을 보내는 객체
    private final RestClient restClient;

    // 3. RestClient 생성 및 GitHub 인증 토큰 설정
    public GitService(
            RestClient.Builder builder,
            @Value("${GITHUB_TOKEN}") String githubToken) {

        this.restClient = builder
                .defaultHeader(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + githubToken)
                .build();
    }

    // 4. GitHub 저장소의 커밋 목록 조회
    public Commit[] getCommits() {
        return restClient.get()
                .uri("https://api.github.com/repos/JunHH3/github-hunter/commits")
                .retrieve()
                .body(Commit[].class);
    }

    // 5. SHA를 이용해 특정 커밋의 상세 정보 조회
    public CommitDetail getCommitDetail(String sha) {
        return restClient.get()
                .uri("https://api.github.com/repos/JunHH3/github-hunter/commits/{sha}", sha)
                .retrieve()
                .body(CommitDetail.class);
    }

    // 6. 추가한 코드 줄 수를 경험치로 변환
    public int getExp(int additions) {
        return 20 + (additions / 10) * 2;
    }

    // 7. 특정 커밋의 경험치 계산
    public int getCommitExp(String sha) {

        // 7-1. 커밋 상세 정보 조회
        CommitDetail detail = getCommitDetail(sha);

        // 7-2. 코드 변경 통계 가져오기
        CommitStats stats = detail.getStats();

        // 7-3. 추가한 코드 줄 수 추출
        int additions = stats.getAdditions();

        // 7-4. 경험치 계산 결과 반환
        return getExp(additions);
    }

    // 8. 조회된 모든 커밋의 경험치 합산
    public int getTotalExp() {

        // 8-1. 커밋 목록 조회
        Commit[] commits = getCommits();

        // 8-2. 경험치 누적 변수 초기화
        int totalExp = 0;

        // 8-3. 커밋을 하나씩 순회
        for (Commit commit : commits) {

            // 8-4. 현재 커밋의 SHA 추출
            String sha = commit.getSha();

            // 8-5. 현재 커밋의 경험치 계산
            int exp = getCommitExp(sha);

            // 8-6. 계산한 경험치를 전체 경험치에 누적
            totalExp += exp;
        }

        // 8-7. 최종 경험치 반환
        return totalExp;
    }

    // 9. 커밋 날짜가 한국 기준 오늘인지 확인
    public boolean isToday(String date) {

        // 9-1. 한국 시간대 설정
        ZoneId korea = ZoneId.of("Asia/Seoul");

        // 9-2. GitHub 커밋 날짜 문자열 변환
        OffsetDateTime commitDateTime = OffsetDateTime.parse(date);

        // 9-3. 한국 시간대로 변환 후 날짜만 추출
        LocalDate commitDate = commitDateTime
                .atZoneSameInstant(korea)
                .toLocalDate();

        // 9-4. 한국 기준 현재 날짜
        LocalDate today = LocalDate.now(korea);

        // 9-5. 날짜가 일치하는지 반환
        return commitDate.equals(today);
    }

    // 10. 오늘 작성한 커밋의 경험치 합산
    public int getTodayExp() {

        //10-1. 커밋 목록 조회
        Commit[] commits = getCommits();

        //10-2. 경험치 누적 변수 초기화
        int totalExp = 0;

        //10-3. 커밋을 하나씩 순회
        for (Commit commit : commits) {

            //10-4. 현재의 커밋의 작성 날짜 조회
            String date = commit.getCommit().getAuthor().getDate();

            //10-5. 오늘 작성한 커밋인지 확인
            if (isToday(date)) {

                //10-6. 현재 커밋의 SHA추출
                String sha = commit.getSha();

                //10-7. 현재 커밋의 경험치 계산
                int exp = getCommitExp(sha);

                //10-8. 오늘의 경험치에 누적
                totalExp += exp;
            }
        }
        //10-9. 오늘의 최종 경험치 반환
        return totalExp;
    }

    // 11. 오늘 작성한 커밋 개수 계산
    public int getTodayCount() {

        //11-1 커밋 목록 조회
        Commit[] commits = getCommits();

        //11-2 커밋 개수 초기화
        int count = 0;

        //11-3 커밋들 하나씩 순회
        for (Commit commit : commits) {

            //11-4 커밋 작성 날짜 조회
            String date = commit.getCommit().getAuthor().getDate();

            //11-5 오늘 작성한 커밋인지 확인
            if (isToday(date)) {

                //11-6 커밋 개수 증가
                count++;
            }
        }
        //11-7 오늘 작성한 커밋 개수 반환
        return count;
    }

    // 12. 오늘의 커밋 통계를 하나의 DTO로 구성
    public TodayStats getTodayStats() {

        //12-1 통계 DTO 객체 생성
        TodayStats summary = new TodayStats();

        //12-2 커밋 목록 조회
        Commit[] commits = getCommits();

        //12-3 통계 누적 변수 초기화
        int commitCount = 0;
        int additions = 0;
        int deletions = 0;
        int exp = 0;

        //12-4 커밋을 하나씩 순회
        for (Commit commit : commits) {

            //12-5 커밋 작성 날짜 조회
            String date = commit.getCommit().getAuthor().getDate();

            //12-6 오늘 작성한 커밋인지 확인
            if (isToday(date)) {

                //12-7 커밋 개수 증가
                commitCount++;

                //12-8 커밋 상세 정보 및 통계 조회
                String sha = commit.getSha();
                CommitDetail detail = getCommitDetail(sha);
                CommitStats stats = detail.getStats();

                //12-9 추가 및 삭제한 코드 줄 수 누적
                additions += stats.getAdditions();
                deletions += stats.getDeletions();

                //12-10 경험치 누적
                exp += getExp(stats.getAdditions());
            }
        }
        //12-11 계산 결과를 DTO에 저장
        summary.setCommitCount(commitCount);
        summary.setAdditions(additions);
        summary.setDeletions(deletions);
        summary.setExp(exp);

        //12-12 최종 통계 반환
        return summary;
    }

    // 13. 전체 경험치를 이용해 레벨 계산
    public int getLevel(int totalExp) {

        //13-1 전체 겸험치를 100으로 나누어 레벨 반환
        return totalExp / 100;
    }

    // 14. 현재 레벨에서 보유한 경험치 계산
    public int getCurrentExp(int totalExp) {

        //14-1 전체 경험치를 100으로 나눈 나머지 반환
        return totalExp % 100;
    }

    // 15. 현재 레벨의 진행 수치 계산
    public int getProgress(int totalExp) {

        //15-1 현제 레벨의 경험치 조회
        int currentExp = getCurrentExp(totalExp);

        //15-2 현재 레벨의 진행 수치 반환
        return currentExp;
    }

    // 16. 레벨 정보를 Level DTO로 구성
    public Level getLevelInfo() {

        // 16-1. 전체 경험치 계산
        int totalExp = getTotalExp();

        //16-2 Level DTO 객체 생성
        Level levelDto = new Level();

        // 16-2. 레벨 관련 데이터 설정(전체경험치, 현재레벨, 현재경험치, 진행수치)
        levelDto.setTotalExp(totalExp);
        levelDto.setLevel(getLevel(totalExp));
        levelDto.setCurrentExp(getCurrentExp(totalExp));
        levelDto.setProgress(getProgress(totalExp));

        return levelDto;
    }

    // 17. 최근 7일간 날짜별 커밋 및 경험치 통계 계산
    public List<DayStat> getWeekStats() {

        // 17-1. 최근 7일을 저장할 리스트 생성
        List<DayStat> week = new ArrayList<>();

        // 17-2. 한국 기준 오늘 날짜 조회
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));

        // 17-3. 6일 전부터 오늘까지 날짜별 통계 객체 생성
        for (int i = 0; i <= 6; i++) {
            LocalDate date = today.minusDays(6 - i);
            DayStat stat = new DayStat(date.toString());
            week.add(stat);
        }

        // 17-4. 전체 커밋 목록 조회
        Commit[] commits = getCommits();

        for (Commit commit : commits) {

            // 17-5. 커밋 날짜를 한국 날짜로 변환
            String date = commit.getCommit()
                    .getAuthor()
                    .getDate();

            OffsetDateTime commitTime = OffsetDateTime.parse(date);

            LocalDate commitDate = commitTime
                    .atZoneSameInstant(ZoneId.of("Asia/Seoul"))
                    .toLocalDate();

            // 17-6. 최근 7일 중 커밋 날짜와 일치하는 날 찾기
            for (DayStat stat : week) {

                if (commitDate.equals(LocalDate.parse(stat.getDate()))) {

                    // 17-7. 일치하는 날짜에 커밋 수와 경험치 누적
                    String sha = commit.getSha();
                    int commitExp = getCommitExp(sha);
                    stat.addCommit(commitExp);
                }
            }
        }

        // 17-8. 최근 7일의 통계 반환
        return week;
    }
}
