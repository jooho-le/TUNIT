# 외부 자료 검수 기록

자동 승인 목록이 아니다. 실제 검토한 manifest 및 근거를 기록한 뒤 사용한다. 사용자별 선호나 개인 키는 여기에 저장하지 않는다.

| 항목 | 현재 상태 |
| --- | --- |
| MusicBrainz 코어 식별 데이터 시험 수집 | Notion에서 비상업 개발 범위로 승인. 실제 MusicBrainz 50~100곡 적재는 미실행 |
| 장르 | provider 자동 수입 OFF. 기존 GENRE UUID·출처·승인 근거 필요 |
| 표지 | 승인된 실제 표지 0건. HTTP 접근 가능성만으로 권리 확정하지 않음 |
| TheAudioDB | 기본 OFF. 개발 키123은 비밀이 아니며 제3자 이미지 권리는 별도 검수 |
| 실제 API smoke | 이전 CLI 검색은 PROVIDER_UNAVAILABLE. 이후 curl은 검색503/Artist 직접200, 새 Java 진단은 검색200/직접200. 각 관측 시각/클라이언트가 달라 원인/영구 복구는 미확정 |
| TheAudioDB metadata | 별도 metadata adapter·기본OFF. 실제 Artist2개·Track11개를13회 조회로 확인. 국내곡 표본은1곡뿐이다. 전체 크레딧은 별도 검수 필요, 일반 국내곡 커버리지 미측정 |
| 수동 최소 시드 | MANUAL_REVIEWED 7아티스트·50곡, 출처/버전 기록. 실제 임시 PostgreSQL에서 CLI dry-run/apply/재적용, 외부 호출0. 실제 개발 DB 적재 없음 |
| 품질 통계 | 시드 DB 제목 검색50/50, 표지/GENRE 각각50/50 누락(미승인 유지). 최소50곡 목표 충족. 실제 외부 공급자의 전체 국내곡 성공률은 미측정 |

검수 행을 추가할 때 필요한 내용: 원본 Artist/Recording MBID, 정확한 Release/Release-Group MBID, 이미지 공급자/원본/최종 URL, 이용 목적, 실제 허가 근거·표시 조건, 검토자와 검토 시각, 대응 manifest의 경로/버전. 단순 체크나 이 파일 작성은 권리 취득의 증거가 아니다.

수동 metadata의 검토 범위/출처는 [시드 대조](manual-seed-review.md), 공급자 장애/추가 검증은 [대응 기록](../../docs/external-music-resilience-review.md)을 따른다. 수동 키는 MBID가 아니며 이미지 권리를 자동 승인하지 않는다.
