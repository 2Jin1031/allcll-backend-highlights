// 원본: src/main/java/kr/allcll/backend/admin/graduation/AdminGraduationSyncService.java 중 학과 정보 동기화 부분만 발췌
// 전부 지우고 다시 넣던 동기화를 (입학년도, 학과코드) → (입학년도, 학과명) 순으로 찾아 갱신하는 upsert로 바꿈. 학과 행 id가 유지돼야 회원이 FK로 학과를 가리킬 수 있음

    void syncGraduationDepartmentInfo() {
        String tabKey = GraduationDepartmentInfoSheetValidator.TAB_KEY;
        GraduationSheetTable graduationSheetTable = fetchAndValidate(tabKey);

        List<GraduationDepartmentInfo> graduationDepartmentInfoList = new ArrayList<>();
        for (List<Object> row : graduationSheetTable.getDataRows()) {
            GraduationDepartmentInfo graduationDepartmentInfo = new GraduationDepartmentInfo(
                graduationSheetTable.getInt(row, "admission_year"),
                graduationSheetTable.getString(row, "dept_nm"),
                graduationSheetTable.getString(row, "dept_cd"),
                graduationSheetTable.getString(row, "college_nm"),
                graduationSheetTable.getEnum(row, "dept_group", DeptGroup.class),
                graduationSheetTable.getEnum(row, "english_target_type", EnglishTargetType.class),
                graduationSheetTable.getEnum(row, "coding_target_type", CodingTargetType.class),
                graduationSheetTable.getString(row, "note")
            );
            graduationDepartmentInfoList.add(graduationDepartmentInfo);
        }

        int addedCount = 0;
        int updatedCount = 0;
        for (GraduationDepartmentInfo sheetDepartmentInfo : graduationDepartmentInfoList) {
            Optional<GraduationDepartmentInfo> savedDepartmentInfo = findSavedDepartmentInfo(sheetDepartmentInfo);
            if (savedDepartmentInfo.isEmpty()) {
                graduationDepartmentInfoRepository.save(sheetDepartmentInfo);
                addedCount++;
                continue;
            }
            savedDepartmentInfo.get().updateFrom(sheetDepartmentInfo);
            updatedCount++;
        }

        log.info("[졸업요건 데이터 동기화] 탭 이름={}, 추가 {}개, 갱신 {}개 완료", tabKey, addedCount, updatedCount);
    }

    private Optional<GraduationDepartmentInfo> findSavedDepartmentInfo(GraduationDepartmentInfo sheetDepartmentInfo) {
        Integer admissionYear = sheetDepartmentInfo.getAdmissionYear();
        return graduationDepartmentInfoRepository.findByAdmissionYearAndDeptCd(admissionYear, sheetDepartmentInfo.getDeptCd())
            .or(() -> graduationDepartmentInfoRepository.findByAdmissionYearAndDeptNm(admissionYear, sheetDepartmentInfo.getDeptNm()));
    }
}
