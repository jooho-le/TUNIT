# 최소 수동 시드의 출처 대조

확인일 2026-11-30. `manual-seed-reviewed.json`은 **7아티스트·50곡**으로 목표50~100곡의 최소 수량을 충족한다. 임의 곡/가짜 MBID로 수량을 채우지 않는다.

| 표시 아티스트 | 곡수 | 대조 출처/버전 |
| --- | ---: | --- |
| BTS | 27 | [공식 BE](https://ibighit.com/legacy/bts/be-ko.html) 7곡(Skit 제외) + [공식 Weverse MAP OF THE SOUL : 7](https://shop.weverse.io/ja/shop/USD/artists/2/sales/3398) 20곡. digital-only/피처링 구분 |
| NewJeans | 10 | [공식 Get Up](https://www.newjeans.jp/discography/bsmjzj) PDCV-5076의6곡 + [공식 New Jeans](https://www.newjeans.jp/discography/kidbwk) PDCV-9009의4곡 |
| Coldplay | 10 | TheAudioDB [Yellow 검색](https://www.theaudiodb.com/api/v1/json/123/searchtrack.php?s=Coldplay&t=Yellow)·[앨범 조회](https://www.theaudiodb.com/api/v1/json/123/track.php?m=2109615)·개별 track ID 조회로 artist111239/album2109615/번호·제목을 모두 대조. 각 행 reference에 실제 endpoint 기록 |
| IU | 2 | [EDAM 공식 발매 공지](https://www.edam-ent.com/html/sub02/sub02_0201.php?bbsCode=b_notice02&idx=87&page=1&vType=view), 2026-09-10 digital single의 번호가 붙은 곡명 사용 |
| The Beatles | 1 | [공식 Come Together 정보](https://www.thebeatles.com/come-together), Abbey Road의 원래 studio song. 개별 remaster MBID를 주장하지 않음 |

위 표는 대표 아티스트 기준50곡이다. Halsey·Sia를 별도 아티스트로 등록해 각각 FEATURED 관계를 연결하므로 전체 아티스트는7명·참여 관계는52개다. 일반 ON과 디지털 전용 Sia 피처링 버전을 구분해 다른 키로 보존한다. Coldplay 조회 후보는 응답의 실제 ID/artist/album을 확인한 뒤에만 채택했으며 연속 ID라는 이유로 데이터/MBID를 만들지 않았다.

검토자는 `Codex: public metadata source comparison`으로 명시했다. 검토 범위는 공개된 곡명·표시 아티스트·앨범·번호/버전의 사실 정보다. `credits`는 사용자 취향에 쓰는 대표/피처링 아티스트 관계이며 밴드의 개별 멤버·작곡/제작/세션 참여자를 확장하지 않는다. 별도 녹음/기존 카탈로그와 같다고 확정할 때는 추가 reuse 검수가 필요하다. 소프트웨어/이 기록은 이미지 사용권이나 출시 승인을 부여하지 않는다.

`MANUAL_REVIEWED` 출처와 자체 관리 키를 사용한다. 안정된 internalId는 이 시드용 로컬 UUID이며 MusicBrainz MBID로 취급하지 않는다. 리마스터/라이브·다른 판본으로 자동 확장하지 않는다. 각 행의 approval.reference와 version을 확인하고, 재적용 시 externalId/internalId를 유지한다.

**이미지/음원/가사 저장0건, 직접 음악 URL0건, GENRE 승인0건**이다. 표지·장르·외부 링크는 null/빈 배열이며 화면은 기존 Art·YouTube Music 검색으로 대체한다. 실제 개발/운영 DB에 적용한 데이터가 아니다.

실제 임시 PostgreSQL의 기본 dry-run/명시 apply/재적용과 source/UUID/검색/전체 참여자 역할/누락 검증은 `ReviewedCatalogImportTest.realNonWebCliImportsReviewedSeedOfflineAndRepeatsWithoutDuplicates`가 담당한다. 최소50곡 조건도 검사한다. 결과는 `backend/build/reports/manual-seed-quality.json`에 남는다. DB 내50개 제목 검색이 모두 성공해도 국내 음악 전체에 대한 공급자 검색 성공률로 해석하지 않는다.

검토를 확장할 때는 곡명만 추가하지 않고 실제 앨범/버전·전체 대표/피처링 크레딧·출처·안정된 키·승인 기록을 함께 대조한다. 추가 확인이 어려운 항목은 REVIEW로 남긴다.
