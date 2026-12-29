package org.sopt.transfertraceai.domain.exam;

public enum ExamSchoolStyle {
    HONGIK("홍익대학교", """
            홍익대학교 편입 인문 영어의 공개 참고 형식을 따른다.
            어휘는 격식 있는 영어 문장 속 표현의 가까운 뜻을, 문법은 표시된 표현의 오류를 묻는다.
            논리는 학술적·인문사회적 문맥에서 빈칸을 완성하게 하고 독해는 하나의 지문으로 주제·세부 내용·추론을 묻는다.
            모든 지문과 문항은 연습용으로 새로 작성한다.
            """);

    private final String schoolName;
    private final String guidance;

    ExamSchoolStyle(String schoolName, String guidance) {
        this.schoolName = schoolName;
        this.guidance = guidance;
    }

    public String schoolName() {
        return schoolName;
    }

    public String guidance() {
        return guidance;
    }
}
