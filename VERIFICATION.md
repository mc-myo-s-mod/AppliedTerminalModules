# Applied Terminal Modules 검증 기록

## NeoForge 1.21.1 · United Terminal의 JEI 전송

### Myotus 범용 처리로 전환

ATM의 United 전용 JEI 등록과 Extended Terminal 컴파일 의존성을 제거했다. 기본 AE2 메뉴의 일반 클릭은 기존 ATM 처리기가 계속 담당한다. United에서 기본 처리기가 없는 제작법의 버튼은 Myotus가 표시한다.

NeoForge 21.1.265, AE2 19.2.20, Extended Terminal 19.1.0, JEI 19.76.1.484에서 새 ATM JAR와 Myotus 커밋 `14e6544`를 함께 실행했다. Myotus 파일의 버전 표기는 `19.2.0`이지만, 같은 번호의 기존 배포본에는 이 변경이 없다.

- 석재 절단: 일반 클릭으로 카드가 채워지지 않았고, Alt 클릭 후 돌이 20개에서 19개로 줄고 모듈에 1개가 저장됐다.
- 대장장이: Alt 클릭 후 카드에 형판, 다이아몬드 검, 네더라이트 주괴가 각각 1개씩 저장됐다.
- 제작: 원목 13개 중 일반 클릭으로 United 제작칸에 1개, Shift+Alt 클릭으로 제작 모듈에 12개가 저장됐다.

### 이전 ATM 임시 처리 검증 (로컬 기록)

JEI 19.76.1.484, Extended Terminal 19.1.0, Myotus 19.2.0, AE2 19.2.20, NeoForge 21.1.265를 사용했다. United Terminal에서 기본 제작은 동작했지만 석재 절단과 대장장이는 카드를 장착해도 JEI가 최초 배치 시 전송 버튼 자리를 만들지 않았다. [수정 전 석재 절단](run-compat-et-transfer/united1/artifacts/stoneType.png) · [수정 전 대장장이](run-compat-et-transfer/united1/artifacts/smithAlt.png)

ATM에서 United 메뉴의 JEI 기본 처리기가 없는 제작법을 확인한다. 해당 작업대 모듈이 있으면 전송 키 안내로 버튼 자리를 유지한다. 전송 키를 누르면 기존 Myotus가 미리보기와 클릭을 처리한다. 테스트 순서는 다음과 같다.

1. United Terminal에 제작·석재 절단·대장장이 카드를 장착한다. 재료를 준비한 뒤 JEI에서 석재 절단이나 대장장이 탭을 먼저 열고 Alt를 나중에 누른다.
2. [전송 키 안내](run-compat-et-transfer/all2/artifacts/hint.png)와 [Alt를 누른 모습](run-compat-et-transfer/all2/artifacts/smithTarget.png)을 비교한다. 석재 절단에서 [일반 클릭](run-compat-et-transfer/united2/artifacts/plain-server.json)으로는 재료가 이동하지 않았다.
3. [석재 절단의 +](run-compat-et-transfer/all2/artifacts/stoneType.png)를 Alt와 함께 누른다. [서버의 카드](run-compat-et-transfer/all2/artifacts/stone-server.json)에 돌 1개가 들어가고 [결과 슬롯](run-compat-et-transfer/all2/artifacts/stoneResult.json)에 조각된 석재 벽돌이 표시됐다. 대장장이 전송 후 [서버 카드](run-compat-et-transfer/all2/artifacts/smith-server.json)에는 형판·다이아몬드 검·네더라이트 주괴가 각각 하나씩 들어갔다.
4. 판자 제작법에서 일반 클릭 후 Shift+Alt 클릭을 한다. [서버 블록 데이터](run-compat-et-transfer/all2/artifacts/finalBlock-server.json)에서 United 제작칸에 원목 1개, 제작 모듈에 12개를 확인했다. [카드 해제](run-compat-et-transfer/united2/artifacts/noCard-server.json)와 [ET 미설치 시 AE2 제작 터미널](run-compat-et-transfer/absent1/artifacts/ae2.json)도 확인했다.

[빌드](run-compat-et-transfer/fix1.log)와 MCT 통합 서버에서 확인했다. 최종 all2 환경은 ae2-1.21.1의 활성 JAR 77개 중 ATM만 수정본으로 교체하고 MCT 클라이언트를 추가한 테스트 월드다. 처음에 Observable의 첫 접속 안내를 MCT가 월드 생성 전에 기록하면서 접속에 실패했다. 실제 팩과 동일하게 빈 `observable_announce` 파일을 테스트 환경에 두고 다시 접속했다. 무선 United 메뉴도 등록 대상으로 추가했으며 무선 단말기의 인게임 동작은 별도 확인하지 않았다. 실행 기록 링크는 로컬 검증 폴더를 참조한다.

## 엔더 상자 모듈과 패널 크기 · 2026-12-25 KST

바닐라 엔더 상자, EnderChests, Ender Storage, DimStorage 카드를 각각 구현했다. 바닐라는 터미널을 보는 플레이어의 엔더 상자를 연다. 외부 모드는 전용 카드를 들고 상자에 **Shift+우클릭**해서 현재 채널에 연결한다. 카드에는 채널과 소유 범위만 저장한다. 연결한 블록이나 청크를 계속 로드할 필요가 없다.

[제작법과 조작법](readme/README.ko.md#엔더-상자-카드) · [한국어 화면](readme/ender_chest_modules_ko.png) · [영어 화면](readme/ender_chest_modules.png) · [JAR 해시와 검증 수치](run-verification-ender/summary.json)

### 빌드와 선택 의존성

| 대상 | Myotus | 최종 JAR SHA-256 앞 12자리 | 상자 모드 설치 GameTest | 상자 모드 미설치 GameTest | 전용 서버 |
| --- | --- | --- | --- | --- | --- |
| Forge 1.20.1 | `15.3.1-SNAPSHOT` | `7fc6a6ca71d5` | [75/75](run-verification-ender/releaseAll.log) | [75/75](run-verification-ender/releaseNone.log) | [기동과 저장](run-verification-ender/dedicated0.log) |
| NeoForge 1.21.1 | `19.3.1-SNAPSHOT` | `d94756fb02c5` | [82/82](run-verification-ender/releaseAll.log) | [82/82](run-verification-ender/releaseNone.log) | [기동과 저장](run-verification-ender/dedicated1.log) |
| NeoForge 26.1.2 | `26.3.1-SNAPSHOT` | `9de7c15dc484` | [29/29](run-verification-ender/releaseAll26.log) | [27/27](run-verification-ender/releaseNone26.log) | [기동과 저장](run-verification-ender/dedicated2.log) |

- 세 버전 모두 `compileJava`, `test`, `build`를 통과했다. [루트 빌드](run-verification-ender/latestBuild.log)와 [26.1.2 빌드](run-verification-ender/latestBuild26.log)에서 로더별 JUnit 작업은 `NO-SOURCE`다. 공통 JUnit은 격자 5개, 주소 3개, 제작법 전송 계획 6개로 총 14개가 통과했다. [루트 runData](run-verification-ender/data.log)와 [26.1.2 runData](run-verification-ender/data26.log)도 실행했다.
- JAR에서 각 카드의 모델, 16×16 PNG, 세 레이아웃, 한국어·영어 GuideME 문서, 제작법을 검사했다. 모듈 제작법은 각각 16개, 16개, 15개다. 검증 클래스와 외부 모드 클래스는 배포용 JAR에서 제외했다.
- Modrinth Maven의 로더별 버전 ID를 사용했다. 개별 설치 조합도 확인했다. [EnderChests](run-verification-ender/onlyEC.log), [Ender Storage](run-verification-ender/onlyES.log), [DimStorage](run-verification-ender/onlyDim.log), [26.1.2 Ender Storage](run-verification-ender/onlyES26.log), [26.1.2 DimStorage](run-verification-ender/onlyDim26.log) 기록은 공통 GameTest 정리 및 최종 화면 수정 전 실행이다.
- [EnderChests 배포 목록](https://www.curseforge.com/minecraft/mc-mods/enderchests/files/all)에서 26.1.2용 파일을 확인하지 못해 이 버전에서는 카드 ID만 유지하고 연동, 제작법, 가이드를 비활성화했다. 26.1.2 기본 개발 버전은 NeoForge `.97`이다. Ender Storage `2.15.0.197`과 CodeChickenLib `4.8.0.541`을 사용하는 환경에서는 `.114`로 검증했다.
- 전용 서버는 각 버전에서 루프백 주소로 실행해 `list`와 정상 저장 및 종료를 확인했다. 초기 26.1.2 실행에서 기동 완료 전에 종료 명령을 보내 오류가 발생해, 별도 실행으로 기동과 저장을 재확인했다.

### 화면과 원본 저장소

실행 중인 사용자 모드팩과 분리한 MCT Docker 클라이언트를 사용했다. Windows Gradle `runClient`는 별도로 실행하지 않았다. 아래 세 클라이언트의 ATM JAR은 최종 빌드와 바이트가 일치한다. 실제 클릭 후 서버 인벤토리를 읽고, 다시 넣은 뒤 원본 상자를 열어 확인했다.

| MCT 환경 | 4열 · 6열 · 9열 | 서버와 원본 슬롯 확인 |
| --- | --- | --- |
| Forge 47.4.17, AE2 15.4.12 | [4열](run-verification-ender/b3/artifacts/four.png) · [6열](run-verification-ender/b3/artifacts/six.png) · [9열](run-verification-ender/b3/artifacts/nine.png) | Ender Storage의 [에메랄드 12개](run-verification-ender/b3/artifacts/received-server.json)를 꺼냈다가 [원본 0번](run-verification-ender/b3/artifacts/nativeRestored.json)에 반환했다. |
| NeoForge 21.1.265, AE2 19.2.20 | [4열](run-verification-ender/a5/artifacts/smallAgain.png) · [6열](run-verification-ender/a5/artifacts/six.png) · [9열](run-verification-ender/a5/artifacts/nine.png) | DimStorage 37번의 [금 14개](run-verification-ender/a5/artifacts/received-server.json)를 꺼냈다가 [원본 53번](run-verification-ender/a5/artifacts/nativeRestored.json)에 반환했다. |
| NeoForge 26.1.2.114, AE2 26.1.12-beta | [4열](run-verification-ender/c3/artifacts/four.png) · [6열](run-verification-ender/c3/artifacts/six.png) · [9열](run-verification-ender/c3/artifacts/nine.png) | 바닐라 [다이아몬드 11개](run-verification-ender/c3/artifacts/received-server.json)를 꺼냈다가 [서버 EnderItems](run-verification-ender/c3/artifacts/nativeAfter-server.json)와 [원본 0번](run-verification-ender/c3/artifacts/nativeRestored.json)에서 확인했다. |

- 1.21.1에서 실제 상자에 연결한 [Ender Storage e9c](run-verification-ender/a2/artifacts/bind1-server.json), [EnderChests 1B5](run-verification-ender/a2/artifacts/bind2-server.json), [DimStorage 37](run-verification-ender/a2/artifacts/bind3-server.json)이 [월드 재접속 후](run-verification-ender/a3/artifacts/installed-server.json)에도 유지됐다.
- 열린 터미널의 창 크기를 바꿀 때 열 수가 유지되던 문제와, 1920×1080 GUI 배율 4에서 [패널들이 겹치던 문제](run-verification-ender/a4/artifacts/scale4.png)를 고쳤다. AE2 툴바 옆 공간에 따라 9×3, 6×3, 4×2로 바뀐다. 스크롤은 고정 서버 슬롯의 표시 범위만 바꾼다. [4열에서 마지막 줄로 이동](run-verification-ender/a5/artifacts/bottom4.png)한 뒤 6열과 9열을 거쳐 [4열로 복귀](run-verification-ender/a5/artifacts/smallAgain.png)해도 138번 메뉴 슬롯이 같은 금 14개를 가리켰다. 더 작은 창과 임의의 다른 패널 조합에서 무겹침을 보장하지는 않는다.
- 1.21.1 JEI Client Smoke는 [상자 모드 설치](run-verification-ender/s6/logs/client-atm.log)와 [미설치](run-verification-ender/s7/logs/client-atm.log)에서 한·영 34페이지씩, 세 레이아웃의 제목 폭, 드래그와 스냅, 위치 초기화 검사를 통과했다. [한국어 가이드](run-verification-ender/s6/clients/atm/build/reports/client-smoke/jei/ko_kr-ender_storage_module.png)도 캡처했다. 한 차례 [충전 패널 놓기 검사](run-verification-ender/s3/logs/client-atm.log)가 실패했다. 입력 해제와 애니메이션 검사를 분리하고 두 조건을 유지했다. 설정 디렉터리를 컨테이너 내부에 둔 재실행에서는 재현되지 않았다. 원인은 확정하지 않았다.
- 격리 환경에서 외부 인증과 Realms 연결 실패 기록이 있다. Forge의 JAR 로드와 월드 저장 중 MCT 응답이 지연돼 화면 상태를 재조회했다. 최종 플레이 기록은 세 환경에서 모두 월드 저장을 확인한 뒤 종료했다.

### 권한과 동시 조작

- 1.21.1에서 에메랄드로 팀 채널을 만든 뒤 [#atm_team / 1B5 연결](run-verification-ender/a4/artifacts/teamLink-server.json)을 확인했다. 팀 해산으로 [기존 메뉴가 닫혔고](run-verification-ender/a4/artifacts/afterDisband.json) 재진입 시 [접근 권한 없음](run-verification-ender/a4/artifacts/teamDenied.png)이 표시됐다. 비활성 슬롯 166번을 직접 눌러도 [서버 인벤토리](run-verification-ender/a4/artifacts/deniedInv-server.json)에 아이템이 들어오지 않았다. [기존 팀 상자의 자수정 17개](run-verification-ender/a4/artifacts/legacyTeam.json)와 [같은 색의 공개 상자 철 13개](run-verification-ender/a4/artifacts/publicAfter.json)를 구분했다. Forge와 1.21.1 GameTest에도 권한 변경 직후와 동기화 이후 검사를 넣었다.
- [Forge 전용 서버](run-verification-ender/mp1/server.log)에 MCT 두 클라이언트가 동시에 접속했다. 같은 터미널의 바닐라 상자는 플레이어별로 분리되고 외부 공개 채널은 공유됐다. [첫 사용자](run-verification-ender/mp1/artifacts/duel-events.json)와 [두 번째 사용자](run-verification-ender/mp1/second/duel-events.json)가 3ms 간격으로 같은 슬롯을 눌렀을 때 한 명만 에메랄드 12개를 받았다. 간격은 클라이언트의 입력 전송 시각 기준이다.
- 개인 채널의 [타인 연결 시도](run-verification-ender/mp1/second/bindDenied-server.json)와 [숨은 슬롯 클릭](run-verification-ender/mp1/second/deniedExact.json)을 차단했다. 다른 연결로 바뀌면 [기존 사용자 메뉴](run-verification-ender/mp1/second/swappedOther.png)가 닫혔다. [패널 이동과 재진입](run-verification-ender/mp1/artifacts/movedOpen.png), [더블클릭 수거 제한](run-verification-ender/mp1/artifacts/doubleCollect.json)도 확인했다.
- 한 사용자가 [철 13개를 커서에 든 상태](run-verification-ender/mp1/artifacts/ownerCarried.json)에서 다른 사용자가 [카드를 제거](run-verification-ender/mp1/second/removedIron-server.json)했다. 기존 3개와 합쳐 [철 16개](run-verification-ender/mp1/artifacts/ironTotal-server.json)가 남고 [재장착 후 중복](run-verification-ender/mp1/second/noDuplicate.json)은 없었다. 종료 후 [두 플레이어의 저장 데이터](run-verification-ender/mp1/server-check/inventories.json)로 재확인했다. 두 명이 접속한 검증은 화면 재배치 수정 전 Forge에서 진행했다. NeoForge 두 버전은 전용 서버 기동과 통합 서버 인게임 검증을 구분했다.

## Myotus 3.1 스냅샷과 전송 기능 재검증 · 2026-12-23 KST

아래 3.0 기록의 두 문제 중 Forge 설정 탭 전환과 26.1.2의 JEI·PF-EMI 모듈 전송을 다시 확인했다. **Forge에서 JEI·EMI 레시피 창을 왕복할 때는 별도의 상태 유실이 남아 있다.** 이 문서의 증거 링크는 ATM 작업 폴더 안에 보존한 로컬 파일이다.

| Minecraft | Myotus 선언 및 Gradle 원본 | Maven Local SHA-256 앞 12자리 | GameTest | 전용 서버 접속 |
| --- | --- | --- | --- | --- |
| Forge 1.20.1 | `15.3.1-SNAPSHOT` | `f76d694ce1ae` | [71/71](run-verification-transfer-31/gt-powerAfter0.txt) | [EMI](run-verification-transfer-31/current0.txt) |
| NeoForge 1.21.1 | `19.3.1-SNAPSHOT` | `75179d048444` | [78/78](run-verification-transfer-31/gt-powerAfter1.txt) | [EMI](run-verification-transfer-31/current1.txt) |
| NeoForge 26.1.2 | `26.3.1-SNAPSHOT` | `50c53b0660bc` | [26/26](run-verification-transfer-31/gt-powerAfter2.txt) | [PF-EMI](run-verification-transfer-31/current2.txt) |

세 버전의 `compileJava`, `test`, `build` 작업이 성공했다. 로더별 `test`는 `NO-SOURCE`이며 공통 JUnit은 [격자 3개](run-verification-transfer-31/TEST-me.myogoo.appliedterminalmodules.client.PanelGridTest.xml)와 [전송 계획 6개](run-verification-transfer-31/TEST-me.myogoo.appliedterminalmodules.menu.RecipeFillPlanTest.xml)가 통과했다. 1.21.1 GameTest는 Curios와 Accessories를 함께 활성화했다.

- Gradle 구성 10개에서 Myotus 버전과 실제 경로, 해시를 읽었다. ForgeGradle은 매핑된 JAR의 원본 SHA-1을 확인했다. 두 NeoForge 버전은 Maven Local과 직접 대조했다. 세 ATM JAR의 의존성 하한, GuideME 문서 각 26개, Myotus 내부 구현 참조와 리플렉션 부재도 검사했다. [Gradle 8](run-verification-transfer-31/pack8power.txt) · [Gradle 9](run-verification-transfer-31/pack9power.txt) · [해시와 차이 목록](run-verification-transfer-31/resolved.json)
- 최초 대조 때 Myotus 개발 JAR과 Maven Local의 압축 해제 내용이 일치했다. 테스트 도중 세 개발 JAR이 같은 버전으로 갱신됐다. 마지막 비교에서 각 7개 항목이 달랐다. 설정 화면과 클라이언트 설정, 언어 3종, 화면 스타일, 패키지 전용 `PanelDrawing`이다. [공개 시그니처 비교](run-verification-transfer-31/panel-drawing-api.json)에서 ATM의 직접 참조는 없었다. 실행 검증은 표에 적은 Maven Local 파일 기준이다. Myotus 재게시나 변경은 하지 않았다.
- Gradle `runClient`에서 [Forge](run-verification-transfer-31/qaClient-forge.txt)와 [26.1.2](run-verification-transfer-31/qaClient-next.txt)는 타이틀까지 확인했다. 1.21.1은 기존 [JEI](run-verification-transfer-31/qaClient-jei.txt)와 [EMI](run-verification-transfer-31/qaClient-emi.txt) ClientSmoke를 각각 실행했다. 패널과 전송 미리보기, GuideME 두 언어 26페이지씩 통과했다. 이 단계는 최종 서버 전력 배분 수정 전이다.
- 클라이언트 조작은 격리된 MCT로 수행했다. 개발 서버는 Forge 47.4.17, NeoForge 21.1.219와 26.1.2.97이고 MCT 클라이언트는 각각 47.4.17, 21.1.238, 26.1.2.100이다. 새 전송 패킷으로 버전별 로컬 전용 서버에 한 명씩 접속했다. 이 회차에서 두 플레이어 동시 전송은 검사하지 않았다.

### 전송과 서버 아이템 이동

Myotus의 모듈 등록과 Alt 전송 경로를 유지했다. ATM은 클릭 시 최대 전송 플래그와 레시피 ID를 보내고 서버에서 메뉴, 카드, 슬롯, 레시피를 다시 확인한다. Forge 채널은 3, NeoForge 제작·작업대 전송 페이로드는 2로 갱신했다. 클라이언트와 서버의 ATM을 함께 갱신해야 한다. 저장 형식과 아이템 ID는 그대로다.

1. 일반 전송은 한 세트를 채운다. Shift는 기존 입력과 빈칸, 동일 재료의 반복, 정확한 품목별 재고, 슬롯 한도, 잠긴 인벤토리와 ME 전력을 고려해 채운다. 기본 AE2 전송 대상이 있으면 Shift+Alt로 모듈을 지정한다. 결과물은 플레이어가 직접 꺼낸다.
2. 플레이어 인벤토리와 ME에 판자 합계 17개를 주고 상자 제작칸 8곳에 두 개씩 남기는 테스트, 재전송, 석재 절단 60→64, 검의 한 세트 제한을 검사했다. [전력 회귀 사례](run-verification-transfer-31/gt-powerBefore0.txt)에서는 이전 로직이 석탄에 전력을 먼저 소진했다. 수정 후 ME 추출 5회분과 인벤토리 석탄 1개로 석탄과 막대기가 각각 3개씩 들어갔다. 세 버전 모두 통과했다.
3. 26.1.2에서는 선택 의존성인 PF-EMI에 ATM 처리기를 등록했다. [일반 클릭](run-verification-transfer-31/atm-2612-emi-mpp31/mpnormal-module-server.json)은 원목 1개, [Shift](run-verification-transfer-31/atm-2612-emi-mpp31/mpmax-module-server.json)는 남은 12개를 더해 13개가 됐다. [AE2 제작칸](run-verification-transfer-31/atm-2612-emi-mpp31/mpmax-grid-server.json)은 비어 있었다. JEI는 일반 클릭 시 AE2 제작칸을 유지했고 Shift+Alt는 모듈을 채웠다.
4. [MCT 결과](run-verification-transfer-31/results.json) 중 `mpp31`은 최종 ATM JAR과 SHA-256이 일치한 별도 클라이언트다. 세 서버에서 제작 원목 13개, 석재 절단 돌 21개, 대장장이 형판·검·주괴 각 1개를 확인했다. 미리보기와 전송 후 카드 데이터를 분리해 저장했다. 판자 4개, 조각된 석재 벽돌 1개, 네더라이트 검 1개를 꺼내고 카드 4장을 제거·재장착했다. 원목 12개와 돌 20개가 보존됐고 형판·주괴는 각 2개 남았다. [결과물](run-verification-transfer-31/atm-2612-emi-mpp31/results-server.json) · [제거](run-verification-transfer-31/atm-2612-emi-mpp31/removed-server.json) · [재장착](run-verification-transfer-31/atm-2612-emi-mpp31/reopened-server.json)
5. JEI 15.75.0.244, 19.76.1.484, 29.54.0.123과 EMI 1.1.22, 1.1.24, PF-EMI N2tHzL14로 실제 버튼을 조작했다. JEI 통합 서버와 일부 EMI 화면은 전력 계산 수정 전 결과다. 26.1.2의 베틀은 뷰어 없이도 검사했다. 배너 무늬를 화면 절대 좌표로 그리던 경로를 바닐라 베틀의 무늬 스프라이트와 패널 좌표로 바꿨다. [이동 전](run-verification-transfer-31/atm-2612-none-loom31/right.png) · [이동 후](run-verification-transfer-31/atm-2612-none-loom31/moved-result.png) · [서버에 저장된 오른쪽 아래와 왼쪽 아래 무늬](run-verification-transfer-31/atm-2612-none-loom31/moved-result-server.json)

### Myotus 전달용 재현 절차 · Forge 1.20.1

`15.3.1-SNAPSHOT`에서 AE2 제작 터미널에 석재 절단과 베틀 모듈을 설치한다. 돌로 석재 벽돌 반 블록을 선택하고 빨간 현수막과 흰색 염료로 오른쪽 아래 무늬를 지정한다. 플레이어 인벤토리의 판자 위에서 R을 눌러 레시피를 열고 **전송하지 않고** E로 돌아간다.

- JEI에서 [석재 절단 전](run-verification-transfer-31/atm-1201-jei-view31/prejei.png)과 [후](run-verification-transfer-31/atm-1201-jei-view31/afterjei.png), [베틀 전](run-verification-transfer-31/atm-1201-jei-view31/loomBefore.png)과 [후](run-verification-transfer-31/atm-1201-jei-view31/loomAfter.png)를 비교했다. 입력·결과 슬롯이 남은 상태에서 선택 목록만 사라졌다. 다른 무늬를 눌러도 서버에는 이전 무늬가 남았다. [EMI 전용 서버](run-verification-transfer-31/atm-1201-emi-mpt31/afteremi.png)에서도 석재 절단 목록이 비었다. 터미널을 완전히 닫고 다시 열면 복구됐다.
- 같은 조건에서 [Myotus 설정 탭](run-verification-transfer-31/atm-1201-jei-view31/customTab.png)을 왕복하면 [선택 목록이 유지](run-verification-transfer-31/atm-1201-jei-view31/afterTabs.png)됐다. [서버 인벤토리](run-verification-transfer-31/atm-1201-jei-view31/afterTabs-server.json)에 새 무늬와 조각된 석재 벽돌이 반영됐다. NeoForge 두 버전의 EMI에서도 재선택이 됐다.
- Myotus 쪽에서 레시피 뷰어로 화면이 교체될 때 `AbstractContainerMenuMixin`이 `TerminalModuleSlots.onClientMenuClose()`를 호출해 같은 메뉴의 `moduleStates`를 비우는지 확인해 달라. Forge EMI 소스의 `EmiApi`가 `Minecraft.setScreen(new RecipeScreen(...))`을 호출하고 ATM의 목록은 해당 상태가 없으면 비어 있다. 실행 중 호출 스택은 수집하지 않아 원인은 추정이다. 실제 메뉴 종료 시 정리와 다른 터미널의 상태 격리는 유지해야 한다. ATM에는 별도 캐시나 Mixin을 추가하지 않았다.

---

다음은 Myotus 3.0 스냅샷 당시의 이력이다. 현재 전송 지원 여부와 검증 수치는 위 기록을 기준으로 한다.

## Myotus Floating GUI 통합 점검 · 2026-12-23 KST

**결론**　세 버전 모두 기존 터미널 모듈로 유지했다. 실제 카드·메뉴 슬롯과 Myotus의 공통 동작을 함께 사용한다.
빌드, 필수 GameTest, 두 클라이언트의 동시 조작은 통과했다. Forge 설정 탭에서 돌아올 때 작업대 상태가 사라지는 문제와
26.1.2의 전송 제한은 아래에 재현 절차와 함께 기록했다.

### 작업 기준과 의존성

검사 대상은 로컬 Myotus `dev` 작업 트리와 `docs/floating-gui.md`였다. 확인 당시 `b8fc313`이었고 로컬의
`origin/dev` 추적 참조보다 14커밋 앞서 있었다. 추적 파일 변경과 미추적 파일은 없었다.
ATM은 작업 시작 전부터 변경 파일이 있는 `refactor/myotus-ecosystem-20261013`이므로 시작 시점의 파일을 기준으로 비교했다.
아래 버전은 시작할 때 이미 설정되어 있었다. 의존성 재게시나 버전 변경은 하지 않았다.

| Minecraft | Gradle 개발 환경 | AE2 | 선언 및 실제 Myotus | 개발 JAR과 Maven Local의 동일한 파일 수 |
| --- | --- | --- | --- | ---: |
| 1.20.1 | Forge 47.4.17 · Java 17 | 15.4.10 | `15.3.0-SNAPSHOT` | 369 |
| 1.21.1 | NeoForge 21.1.219 · Java 21 | 19.2.17 | `19.3.0-SNAPSHOT` | 350 |
| 26.1.2 | NeoForge 26.1.2.97 · Java 25 | 26.1.10-beta | `26.3.0-SNAPSHOT` | 358 |

- Gradle의 `compileClasspath`와 `runtimeClasspath`, 별도 GameTest 소스 세트가 있는 1.20.1·26.1.2의 테스트 컴파일 및 실행 경로를 조사했다. 열 개 구성 모두 Myotus가 하나씩 해석되었다. 배포용 메타데이터의 의존성 하한도 일치한다.
- ForgeGradle의 실제 파일은 `15.3.0-SNAPSHOT_mapped_official_1.20.1`이다. 매핑 입력의 `orig`가 Maven Local 원본의 SHA-1 `780e5cc313ef9c60e9a9ebb65a9c877b60c5a6a9`와 같다. 개발 JAR과 Maven Local JAR은 압축 파일 해시가 달랐고 내부 파일별 SHA-256은 모두 같았다. 두 NeoForge 버전은 원본 JAR의 SHA-256까지 일치했다.
- 일반 ATM JAR에 각각 76·74·69개 클래스와 언어별 13개씩 GuideME 페이지가 들어 있다. 테스트 클래스, Myotus 내부 패키지 참조, 리플렉션 호출은 없었다. 별도 개발 클라이언트 검사 후 일반 설정으로 다시 빌드했다.

### 구조 변경

| 영역 | 작업 전 | 작업 후 |
| --- | --- | --- |
| 등록 | 버전별 클라이언트에서 패널과 레시피 대상 반복 등록 | 로더 진입점 `TerminalModulesClient`에서 `ModulePanels.register()` 호출. 카드별 위젯과 전송 대상은 한 곳에서 등록 |
| 레이아웃 | 일부 스타일과 위젯만 공유하고 패널별로 격자·페이지·영역 계산 반복 | 순수 Java `PanelGrid`, `ModulePanelLayout`, `ModulePanelStyle`에서 ScreenStyle 좌표와 슬롯 배경, 미리보기, 클릭 위치 공유 |
| 장비·제작·충전 | 버전별 패널 구현 | 공통 `GearModulePanel`, `CraftingModulePanel`, `ChargingModulePanel`. 렌더러 차이는 `StyledSlotPanel`과 `PanelGraphics`에서 처리 |
| 작업대·보급 | 화면 이벤트, 그리기, 레시피·패킷 코드가 같은 클래스에 섞여 있음 | 공통 `WorkstationPanel`·`RestockPanel`과 버전별 `WorkstationModulePanel`·`RestockModulePanel`로 분리 |
| 전송 | 재료 예측, EMI 버튼, 슬롯 의미와 작업대 정의 반복 | `TransferPreview`, `ModuleSemantics`, `WorkstationKind` 공통화. 1.20.1·1.21.1의 EMI 처리와 두 NeoForge의 JEI 처리 공유 |
| 개발 검사 | 리플렉션, 동적 프록시, 테스트 전용 키 Mixin | 실제 타입과 공개 API, 테스트 화면의 패널 생성 관찰, 테스트 전용 리소스 사용. 테스트 전용 Mixin 제거 |

- `MyotusAPI.Client.registerTerminalModule` 및 `registerTerminalModuleRecipeTransfer`로 등록한다. `ITerminalModuleCard`, `ITerminalModuleProvider`, 서버 슬롯 순서와 검증, 카드 ID 및 저장 형식은 유지했다.
- 실슬롯 패널은 `AbstractSlotTerminalModuleWidget`, 보급의 9개 견본은 `AbstractTerminalModuleWidget`을 사용한다. Myotus가 드래그, 스냅, 애니메이션, 입력 캡처, 겹침 순서, 원본 슬롯 보호, 실슬롯 아이템·강조 표시, 설정 및 `myotus-module-positions.json`을 소유한다. 기존 구현도 상당 부분 위임하고 있었다. 별도 `FloatingPanel`이나 입력 관리자를 추가하지 않았다.
- ATM은 모듈 PNG, ScreenStyle의 배경·슬롯 홈·제목·화살표, 콘텐츠, 서버의 실제 기능을 담당한다. 5열 2행 장신구 스크롤은 현재 보이는 슬롯 열 개를 고르는 데 필요하다. 작업대 선택지와 보급 견본도 메뉴 실슬롯과 역할이 다르다.
- Forge의 모루 이름 변경은 AE2 15의 protected `AEBaseScreen.switchToScreen`을 호출하는 클라이언트 전용 Invoker 한 개를 사용한다. 부모 화면의 실제 슬롯 저장·복구 절차를 보존한다. 두 NeoForge 버전은 공개 메서드를 사용하고 ATM의 Mixin은 없다.
- 카드에 남는 재료·도구, 플레이어 장비, 버전별 전송 대상에 맞춰 GuideME 한국어·영어 및 툴팁을 수정했다. 기존 카드와 GUI PNG, ScreenStyle JSON, 데이터 생성 결과는 변경하지 않았다.

### 실행 및 검증 범위

| 버전 | 필수 GameTest | Gradle `runClient` | MCT 동시 장착 | 전용 서버 |
| --- | ---: | --- | ---: | --- |
| Forge 1.20.1 | 67/67 | 타이틀 화면 진입 | 11종 | 2명 접속 |
| NeoForge 1.21.1 | 74/74 | 기존 ClientSmoke를 JEI·EMI 각각 통과 | 12종 | 2명 접속 |
| NeoForge 26.1.2 | 22/22 | 타이틀 화면 진입 | 11종 | 2명 접속 |

- 세 버전에서 `compileJava`, `test`, `build`, `runGameTestServer`, `runClient`, `runServer`를 실행했다. 로더별 일반 `test`는 `NO-SOURCE`이며 `common:test`는 그리드 좌표·페이지 경계·스크롤 3건을 통과했다. 손으로 작성한 설명서와 언어 리소스만 달라져 `runData`는 실행하지 않았다.
- 1.21.1 GameTest는 Curios·Accessories 둘 다, 각각 단독, 둘 다 없음의 네 구성에서 매번 74건을 통과했다. 해당 모드가 없으면 일부 검사가 조건부로 종료된다. 296개의 독립 테스트로 합산하지 않았다.
- 1.21.1은 별도 데스크톱 및 복사한 월드에서 `-Pclient_smoke=true -Penable_curios=true -Penable_accessories=true`로 JEI와 EMI를 따로 실행했다. 스타일 12개, 실슬롯 10개인 제작 패널, 제목 이동과 화면 밖 버튼 해제, 이동 중 결과 보호, 작업대 및 보급 모듈, Accessories 슬롯 18개, AE2 설명서의 두 언어 26페이지와 아이템 미리보기를 검사했다. 전송 사전 검사는 시뮬레이션이다. Forge와 26.1.2에는 같은 전용 ClientSmoke가 없어 테스트 전용 리스너로 타이틀 화면을 확인한 뒤 종료했다.
- 아래 실조작은 Docker에서 MCT가 구동하는 독립 Minecraft 클라이언트로 수행했다. Forge 47.4.17 및 NeoForge 21.1.238·26.1.2.100을 사용했다. Gradle 개발 런타임과 MCT의 NeoForge 패치 버전이 다르며 전용 서버는 Gradle 버전이다. 운영 월드나 설치 인스턴스는 사용하지 않았다.
- 최종 패키지의 내부 파일과 일치하는 17개 클라이언트 구성에서 주요 검사를 재확인했다. JEI·EMI 보조 버전, 26.1.2 PF-EMI, EMI 장식 버튼은 별도 실행 기록이다. 구버전 로더의 일부 보조 검사는 마지막 EMI 버튼 통합이나 설명 수정 전에 실행했다.

### 실제 화면과 서버 기록

1. 장비, 제작, 충전, 석재 절단, 모루, 대장장이, 숫돌, 베틀, 지도 제작, 보급의 기본 10종에 Curios를 추가했다. 1.21.1에서는 Accessories도 함께 사용했다. 격리 월드의 Myotus 업그레이드 슬롯을 16칸으로 설정하고 스크롤로 마지막 카드까지 장착·회수했다. 카드 해제 후 서버 목록이 비었고 재장착 카드 수와 종류가 일치했다.
2. 스냅을 켜고 제작 패널을 장비 위에 놓은 뒤 제작 입력과 투구의 중심을 겹쳤다. Forge·26.1.2는 (267, 145), 1.21.1은 (267, 143)에서 같은 좌표를 눌렀다. 제작 패널이 위일 때 서버 카드의 5번 입력에 원목 두 개가 들어갔다. 노출된 장비 제목을 눌러 앞으로 가져온 뒤에는 투구만 집혔다. AE2 기본 영역 쪽으로 끌었을 때 보호 영역을 피했고 기본 제작 칸은 독립적으로 작동했다.
3. 메뉴 재진입 시 저장된 위치와 실슬롯 좌표가 유지됐다. 설정 화면에서는 모듈이 숨겨졌다. Myotus 위치 초기화 후 JSON은 `{}`가 되고 제작 첫 칸은 버전 순서대로 (250, 203), (250, 201), (250, 203)으로 돌아왔다. 설정 탭 전환 시 Forge의 작업대 선택 상태에는 별도 문제가 있다.
4. 1920×1080에서 배율 2→3으로 바꾸어 960×540 및 640×360 GUI를 비교했다. 좁은 화면에서는 일부 패널이 겹쳤다. 제목을 눌러 제작 패널을 앞으로 옮긴 뒤 결과를 회수했다. 서버의 판자는 4→8개, 카드 재료는 1→0개였다. 장비 카드 제거 후 슬롯 객체가 마지막 좌표를 보유해도 그 위치를 클릭하면 커서는 비어 있고 서버의 투구는 장착 상태였다.
5. 실입력과 결과를 서버의 카드·인벤토리·장착 데이터에서 확인했다. 조각된 석재 벽돌, 이름을 `ATM-QA`로 바꾼 철 검, 형판을 소비한 네더라이트 검, 다이아몬드 곡괭이 두 개를 합친 결과 한 개, 흰색 무늬 현수막, 같은 ID의 지도 두 장을 회수했다. 무선 터미널은 1,600,000 AE까지 충전됐다. 철괴 5개를 저장한 뒤 보급 목표를 5→3으로 바꾸고 두 번 눌러도 플레이어 3개와 ME 셀 2개로 유지됐다. 충전량과 보급 목표는 재장착 후에도 남았다.
6. 선택 모드가 없는 상태로 기본 모듈을 사용했다. 별도 QA 데이터 팩으로 Curios 반지 슬롯 14개를 만들고 자수정 조각을 장착했다. 1.21.1에서는 Accessories에 에메랄드도 장착했다. 스크롤 후 첫 칸이 숨고 11번째가 노출됐다. 모듈 카드가 일반 인벤토리에 있는 시점의 플레이어 NBT에서 장착물이 각각 해당 모드의 저장 영역에 한 개씩 있음을 확인했다. 재장착 후 원래 슬롯에서 회수했다. Accessories는 기존 구현대로 1.21.1만 활성화되며 호환 레이어 모드는 이번 실험에 포함하지 않았다.
7. 로컬 전용 서버에서 서로 다른 장비를 착용한 두 플레이어가 같은 터미널을 열었다. 카드 제거와 다른 플레이어의 투구 클릭을 3·3·8ms 차이로 보냈다. 장비 카드 한 장이 반환됐고 두 사람의 투구와 보조 손이 보존됐다. 원목 한 개에서 두 플레이어가 똑같이 판자 네 개를 미리 본 뒤 6·1·1ms 차이로 결과를 클릭했다. 서버에는 한 사람만 네 개를 받았으며 재료와 양쪽 커서는 비었다. 시간은 클라이언트 입력 발송 간격이다. 장시간 부하·지연·재전송이나 외부 네트워크까지 보장하는 검사는 아니다.

### JEI·EMI·REI

| 버전 | AE2가 터미널 제외 영역을 제공하는 뷰어 | 추가 처리 | 3×3 제작법 일반 클릭 → Alt+클릭 |
| --- | --- | --- | --- |
| 1.20.1 | JEI·EMI·REI | ATM 별도 영역 없음 | JEI·EMI 모두 AE2 → ATM |
| 1.21.1 | EMI·REI | ATM JEI가 `AEBaseScreen.getExclusionZones()` 전달 | JEI는 ATM → ATM, EMI는 AE2 → ATM |
| 26.1.2 | JEI | Myotus `TerminalExclusions`가 EMI·REI에 전달 | JEI는 AE2 → AE2, PF-EMI는 둘 다 이동 없음 |

- 검사한 고정 버전은 JEI 15.71.0.223, 19.19.3.224, 29.46.0.108 및 EMI 1.1.22의 두 로더 빌드다. 추가로 JEI 15.75.0.244, 19.76.1.484, 29.54.0.123과 NeoForge 1.21.1 EMI 1.1.24에서도 대상이 같았다. 서버에서 `north.craftingGrid`와 `north.myotusUpgrades`를 각각 확인했다. 일반 전송과 Alt 전송 사이에 재료를 꺼냈다.
- AE2 19.2.17에는 기본 JEI 처리기가 없어 ATM의 범용 전송이 일반 클릭도 받는다. JEI 19.19에는 Myotus의 `RecipeTransferUtilMixin` 경로가 있다. 두 클릭의 목적지가 같으므로 화면 결과만으로 Alt 분기 실행을 구분하지 않았다.
- JEI는 세 버전에서, EMI는 1.20.1·1.21.1에서 석재 절단과 대장장이 전송 후 결과를 꺼내고 형판과 재료 소비를 확인했다. EMI의 모듈 아이콘은 `show-recipe-decorators`를 켠 별도 검사에서 확인했다.
- REI 12.1.785, 16.0.799, 26.1.819에서 제작 패널을 목록 위로 옮겨 빈 영역과 실제 수동 입력을 확인했다. 카드에 원목 두 개를 남긴 상태로 터미널 재진입, 카드 해제 및 재장착까지 검사했다. REI 전송 지원을 의미하지 않는다.
- 일반 Floating GUI용 Myotus JEI 플러그인은 `FloatingPanels.exclusionAreas`를 조회한다. 1.21.1의 터미널 영역 전달은 여전히 필요하다. 다른 두 버전은 AE2의 JEI 처리기를 사용한다. 모듈 내부의 스크롤이나 전송 로직과 제외 영역은 별도 책임이다.

### 남은 문제와 재현 방법

**Forge 1.20.1 · Myotus 설정 탭 전환 후 작업대 선택 상태가 사라짐**

1. 석재 절단 모듈에 돌을 넣고 결과를 선택한다. AE2 설정만 방문한 뒤 다른 결과를 고르면 정상적으로 바뀐다.
2. 같은 터미널에서 설정을 열고 Myotus 탭으로 전환한 후 돌아온다. 위치 초기화를 누르지 않아도 재현된다.
3. 재료와 이전 결과가 슬롯에 남아 있지만 선택지가 비고 다른 레시피를 클릭해도 결과가 바뀌지 않는다. 베틀의 무늬 선택도 영향을 받았다. 터미널을 닫고 다시 열면 남은 재료로 새 결과를 선택할 수 있다. 두 NeoForge 버전에서는 전환 후에도 다른 결과를 고를 수 있었다.

Forge Myotus의 `TabbedTerminalSettingsScreen.selectTab`은 같은 메뉴를 사용하는 탭에 `Minecraft.setScreen`을 호출한다.
1.20.1의 `AbstractContainerScreen.removed`가 `menu.removed`를 부르면 `AbstractContainerMenuMixin`을 통해
`TerminalModuleSlots.onClientMenuClose`가 메뉴를 닫힌 상태로 설정하고 `moduleStates`를 지운다.
ATM의 `WorkstationModuleProvider.recipes`와 `patterns`는 공개 `getState`에서 상태를 받을 수 없으면 빈 목록을 반환한다.
같은 메뉴 안의 탭 교체와 실제 메뉴 종료를 구분하는 처리가 Myotus 쪽에 필요하다. ATM에 상태 복사본이나 우회 Mixin은 추가하지 않았다.

**NeoForge 26.1.2 · 기본 제작 전송을 Alt로 바꾸지 못함**

AE2 제작 터미널에 제작 카드를 꽂고 원목 → 판자 레시피의 JEI 전송 버튼을 비교한다. 일반 클릭과 Alt+클릭 모두 기본 제작 칸을 채웠다.
이 버전의 Myotus는 `registerTerminalModuleRecipeTransfer`에서 콜백을 등록하지만 다른 두 버전과 달리 뷰어에서
`TerminalModuleRecipeTransfers.route`를 호출하는 경로를 찾지 못했다. 석재 절단·대장장이는 기본 처리기와 경쟁하지 않아
ATM JEI 처리기로 전송된다. 별도 PF-EMI 빌드 `N2tHzL14`에서는 일반 및 Alt 버튼으로 제작대·작업대 어느 쪽에도 재료가 들어가지 않았다.
ATM 26.1.2에는 기존 EMI 전송 구현이 없고, PF-EMI의 제외 영역 처리는 전송 지원과 다르다. Myotus의 입력 처리를 대체하는 코드는 넣지 않았다.

---

## Historical 1.21.1 verification — 2026-10-14 (Asia/Seoul)

The following results and artifacts apply to the earlier 1.21.1 revision.

## Restock, Loom and Cartography (2026-10-14 03:52 KST)

- Added the three requested modules, bringing the total to twelve. Container and equipment
  loadout modules are deferred. Myotus remains a required dependency; no standalone conversion
  or implementation for the other Minecraft versions was performed.
- Restock stores nine exact-component ghost templates and targets of 1–2304 on its card.
  Configuration copies the server-owned cursor stack without consuming it. Explicit fill
  requests withdraw only the inventory deficit and available destination capacity, respecting
  connection, power, access, view filters, locked slots and stack limits. Duplicate templates
  use the largest target. No background fill or autocrafting is requested.
- Loom and Cartography delegate crafting/consumption to Minecraft's native menus. Loom
  supports pattern items, selection pages and the six-layer limit. Cartography supports scale,
  clone and lock operations, with map colors synchronized using Minecraft map packets.
  The existing output pick-all guard now also protects Loom's SimpleContainer result.
- All three panels use the shared AE2-style frame and Myotus animation, drag, reopen and
  Position Reset behavior. New recipes, card models and English/Korean AE2 GuideME pages are
  included. The guide category contains twelve module links and twenty-six total localized pages.
  Loom and Cartography are native interactions, not JEI/EMI recipe-transfer targets.
- Workstation packet protocol is now version 2 because its synchronized state includes the
  selected banner pattern. Update ATM on both client and server together.
- `compileJava`, `runData` and final root `build` passed. Final release build omitted
  `client_smoke`. Inspection found twelve models, twelve recipes and twenty-six guide pages,
  with no GameTest/smoke classes or embedded optional-mod classes. Both language files have
  the same 58 keys. Ordinary Gradle `test` tasks have no sources.
- Final GameTest runs passed all 76 entries with both Curios/Accessories at 03:49:45, and
  with neither at 03:50:46. Optional integration cases return early when their dependency is
  absent. Fourteen added cases cover Restock persistence, forged/stale requests, power/access,
  filters, locked/full inventories, exact components, shortage and quantity conservation;
  Loom patterns/results; Cartography post-processing and invalid maps; output collection and cleanup.
- Final dedicated server without either optional integration reached `Done (1.812s)!` at
  03:51:08. Console `stop` saved all dimensions and exited successfully at 03:51:33.
- JEI 19.19.3.224 on NeoForge 21.1.219 with both optional mods passed at 03:45:40. The actual
  JEI transfer entry point, registered transfer simulations, seven workstation layouts,
  Restock controls/tooltips/request emission, movement/reset and all twenty-six guide pages
  passed. Accessories exposed eighteen synchronized functional slots. Curios had no slots in
  this fixture, so its client check covered the empty panel only.
- JEI 19.44.0.403 + EMI 1.1.24 on NeoForge 21.1.238 with Curios and without Accessories passed
  at 03:49:06, exercising the native EMI handler, all panels and both guide languages. These
  versions match the target instance's loader/viewers. The initial combined run used the older
  development loader and was rejected by JEI's minimum-version requirement; the final run
  used 21.1.238. Final guide wording was rendered in this combined run.
- Client fixtures do not prove a live server item-transfer round trip. Restock smoke captures
  outbound requests before sending its synthetic menu ID; real item movement is tested on
  the server via GameTests. Map pixels, Loom previews, Restock counts and Korean guide text
  were visually inspected. Fixture fixes used ClientLevel.overrideMapData, the actual panel
  background-click contract and a slot snapshot after AE2 screen initialization.
- Initial Maven Local Myotus was stale. Final verification used an isolated copy of the current
  Myotus 19.2.1-SNAPSHOT build (matching the now-committed `6b9e01e` tree), selected with the
  retained `dependency.init.gradle`; neither Myotus source nor Maven Local was modified here.
  Reports/logs: `neoforge-1.21.1/build/reports/verification-20261014/`.
  Screenshots: `neoforge-1.21.1/build/reports/client-smoke/{jei,both}/`, including `restock/`
  and `workstations/`. Existing optional-target/refmap, mixed-viewer tag and test-world
  missing-Accessories warnings remained; the JEI audit also logged preloaded DataResult classes.
- Deployed ATM and the tested Myotus to `H:/Minecraft/Instances/ae2-1.21.1/mods` after confirming
  the target game was closed. The previous instance had Myotus 19.1.1 and no ATM. The prior
  Myotus JAR and before/after receipts are in
  `.codex-backups/restock-loom-cartography-20261014-035246/` under that instance.
  Source/deployed SHA-256 matched, and all 60 active external metadata mod IDs were unique.
  Existing enabled JEI, EMI and Curios were preserved; Accessories was not installed.
  - ATM: 195,486 bytes; SHA-256 `F35E300C58E5B4FEC0CA1CEB5FC4413A0BBBF44FE1FAC039AFC107C1090B3784`.
  - Myotus: SHA-256 `D8ADBE735AE01346F95CE48E9B0E2551A649A8A2971136724CC1EF183BB647A3`.
- Target-modpack launch/manual gameplay and a multiplayer round trip remain unverified.
  No commit, push or remote publication was performed for this change.

## Five workstation modules and optional Accessories (2026-10-06 14:38 KST)

- Added Stonecutting, Anvil, Charging, Smithing and Grindstone modules. The four
  workstations use Minecraft's native menus and result rules; Charging uses ME power
  for AE2 chargeable items and Forge Energy capabilities. Input stacks return on module
  removal and menu closure. Result slots reject pick-all and partial extraction paths.
- Curios and Accessories are optional, independently guarded integrations. Accessories
  exposes functional slots, uses its native equip checks and requests inventory sync before
  opening. With `accessories_compat_layer`, the Curios card is unavailable to avoid exposing
  the same backing inventory twice. That bridge configuration was source-reviewed only.
- All nine modules use the shared Myotus panel movement/reset behavior. New panels use AE2
  textures and icons. Anvil renaming uses a focused AE2 text field with Done/Cancel/Escape;
  its operation consumes the native XP cost but has no physical anvil durability.
- JEI/EMI and Myotus Alt-transfer now support stonecutting and smithing alongside crafting.
  Transfers use server recipes, ME/player sources and existing access, energy and locked-slot
  checks. They fill one recipe set and do not automatically take output or request autocrafting.
- `compileJava`, `runData` and final root `build` passed. The final release was built without
  `client_smoke`; the ordinary `test` task has no sources. The JAR contains nine item models,
  nine generated recipes, twenty English/Korean AE2 GuideME pages, the result-slot guard mixin,
  and no development smoke classes or embedded optional-mod classes.
- GameTest runs passed: Curios only, 52 entries at 14:17; neither optional mod, 62 entries at
  14:20; Accessories only, 62 entries at 14:26; both, all 62 entries at 14:27. The last ten
  regression cases were added after the Curios-only run. Optional integration cases return
  early when their dependency is absent. Tests cover native workstation results/XP,
  charging/energy accounting, output collection, item return, transfer constraints and
  optional slot behavior. The final both-enabled log is `neoforge-1.21.1/run-gametest/logs/latest.log`.
- Dedicated server with both optional mods reached `Done (0.781s)!` at 14:29:19. Console `stop`
  saved all worlds and exited successfully at 14:29:52.
- Final development client runs passed with JEI at 14:31 and EMI at 14:33, both with Curios and
  Accessories. Checks covered all five new layouts, recipe previews, animated drag and outside
  release, actual Position Reset, rename focus/Escape/Cancel, registered viewer transfer
  preflight and the Myotus selected/sole-module router. Client transfer checks are simulations;
  server item transfer behavior is covered by GameTests.
- Accessories displayed 18 functional slots after a real pre-open synchronization request.
  Its visible slots and click pass-through were checked. The development world had zero
  Curios slots, so that screen check verified the empty panel/tooltip, not Curios item rendering.
  Server Curios slot rules are covered by GameTests. Both languages rendered all twenty guide
  pages and nine indexed module links inside AE2's guide category.
- Retained client logs: `neoforge-1.21.1/build/reports/client-smoke/{jei,emi}/modules-latest.log`.
  Screenshots are in the corresponding `workstations/` folders; default layout, rename and
  optional-slot captures were visually inspected. OpenAL was unavailable, so development
  clients ran without sound. Existing EMI tag-translation and GuideME sprite warnings remained.
- Deployed both the addon and the current Myotus 19.2.1-SNAPSHOT to
  `H:/Minecraft/Instances/ae2-1.21.1/mods` after checking that Minecraft was closed. Myotus is
  required for the new shared widget and recipe-transfer API. Source/deployed SHA-256 matched,
  and all 55 active metadata mod IDs were unique. Backup and hash receipt:
  `.codex-backups/five-terminal-modules-20261006-143827/` under that instance.
  - Addon SHA-256: `4F047C39A81241724CFA200A296DC3828C56BD942034FE97806789FBA74FC295`
  - Myotus SHA-256: `C992D76B4E61BFFCFC4CBCFEEF80098ACBCA4FF754D522622B0D6D96B461B4E4`
- Target Curios/EMI-enabled and JEI-disabled states were preserved; Accessories was not added
  to the target instance. Development versions were Curios 9.5.1, Accessories
  1.1.0-beta.53+1.21.1, JEI 19.19.3.224 and EMI 1.1.22+1.21.1. The target has EMI 1.1.24;
  target-modpack launch/manual gameplay was not performed. Only NeoForge 1.21.1 is implemented.

## AE2 GuideME category update (2026-10-06 13:48 KST)

- Retained the existing `Applied Terminal Modules` root entry inside `ae2:guide` and its
  three child pages. Registered all three pages in GuideME's `applied terminal modules`
  category and placed the native `CategoryIndex` list near the top of both language indexes.
- Development client with EMI passed at 13:47: both languages had the root navigation entry,
  exactly three expected children/category entries and three rendered module links.
  All eight pages, recipes and item-to-page indices also passed. The Korean category screenshot
  was visually checked at `neoforge-1.21.1/build/reports/client-smoke/emi/ko_kr-index.png`.
  Retained log: `neoforge-1.21.1/build/reports/client-smoke/emi/category-latest.log`.
- `compileJava` and release `build` passed. The JAR contains eight guide pages with category
  metadata and no development smoke classes. Production changes are guide resources only;
  server/GameTests and the separate JEI client were not rerun for this update.
- Deployed the addon JAR to `H:/Minecraft/Instances/ae2-1.21.1/mods` after confirming the game
  was closed. SHA-256 matched the build, and all 55 active metadata mod IDs were unique.
  Backup: `.codex-backups/guideme-category-20261006-134831/`. Myotus and viewer states were unchanged.
- Target-modpack launch and manual navigation were not performed. The development client's
  unavailable OpenAL device disabled audio; it did not prevent guide rendering or normal exit.

## Shared crafting panel behavior update (2026-10-05 16:14 KST)

- Replaced the standalone crafting widget's movement/layout code with Myotus's shared panel.
  All three panels now share movement interpolation, snapping, stacking, input capture,
  exclusion zones and automatic left-side placement. The crafting layout keeps AE2 textures
  and adds the same top-edge grip used by the other panels.
- Myotus 19.2.1-SNAPSHOT exposes only the required layout hooks and includes the panel in its
  1.21.1 API classifier. Addon metadata rejects older Myotus versions. The real addon panel
  compiled against the API JAR with the full Myotus implementation excluded from the classpath.
- Myotus `compileJava`, `build` and all 90 unit tests passed. The new regression checks
  constructor safety, interpolated coordinates, all ten rendered/highlighted slots,
  the output-slot input guard, inactive slots and hidden panels.
- Actual AE2 screen smoke checks passed with no viewer (16:07), JEI (16:08) and EMI (16:10):
  animated title drag, blocked terminal overlap, output input blocking during movement,
  outside release, saved position, reopening, viewport resize, the real Position Reset button,
  edge snapping and the shared animation toggle. Each run also rendered eight GuideME pages.
  Screenshots and logs are under `neoforge-1.21.1/build/reports/client-smoke/panels/{none,jei,emi}`.
  The default and snapped captures visibly include the ninth grid item and output item/count.
- The first smoke attempt checked a wall-clock animation using only tick count; client catch-up
  ticks could run before 160 ms elapsed. The check now waits for actual elapsed time; the
  deterministic unit test verifies the exact interpolation midpoint without timing assumptions.
- The release build passed and contains no development smoke classes. Dedicated server startup
  reached `Done (1.057s)!` at 16:11:14; console `stop` saved all dimensions and exited at 16:11:58.
  No crafting/server logic changed, so the previously passing GameTests were not rerun.
- After the user exited the target game, both JARs were deployed to
  `H:/Minecraft/Instances/ae2-1.21.1/mods` at 16:14. Source/deployed SHA-256 matched;
  all 55 active metadata mod IDs were unique. Existing EMI-enabled/JEI-disabled states were preserved.
  Previous JARs are in `.codex-backups/crafting-shared-panel-20261005-161439/` under that instance.
  The manual target-modpack drag experience remains unverified; automated checks above used
  the isolated development client.

## Panel dragging and position reset update (15:10 KST)

- Crafting panel uses AE2 `extra_panels.png`, `Icon.SLOT_BACKGROUND` and `Icon.ARROW_RIGHT`.
  Its title bar supports dragging without consuming native slot clicks.
- All three addon positions use the addon client config and register with Myotus's common
  reset action. Built-in Myotus module removal from the parallel cleanup task is preserved.
- `compileJava` and `build` passed with the updated Maven Local Myotus snapshot. Myotus's
  build/check also passed (89 unit tests, including external position reset and TOML persistence).
- Actual AE2 screen input checks passed without a viewer (15:05), with JEI (15:07), and with
  EMI (15:08): title drag, blocked terminal overlap, release outside the panel, reopen,
  viewport shrink/restore without overwriting the preference, and the actual Myotus settings
  button restoring all module positions. Eight GuideME pages also rendered in each run.
  Screenshots: `neoforge-1.21.1/build/reports/client-smoke/panels/`, including `jei/` and `emi/`.
- The parallel cleanup task verified 26 Myotus and 25 addon GameTests against this Myotus
  implementation. No server crafting logic changed in this update.
- The addon dedicated server reached `Done (0.801s)!` at 15:08:40. Its isolated development
  process was terminated afterward because the launcher's stdin was closed; this was startup
  verification, not a graceful-save test. Client smoke processes exited normally.
- Final JAR contains no `PanelSmoke`, `ViewerSmoke`, `ClientSmoke` or `JeiSmoke` classes.
- Deployed both JARs to `H:/Minecraft/Instances/ae2-1.21.1/mods`; source/target SHA-256 matched
  and active mod IDs were unique. Prior JARs are in
  `.codex-backups/terminal-panel-drag-reset-20261005-151052/` under that instance.
- Target-modpack manual GUI interaction remains unverified; automated screen input checks
  above ran in the isolated development client. Existing viewer enable/disable states were preserved.

## Initial implementation verification

Environment: Java 21.0.11, Gradle 8.14, NeoForge 21.1.219, AE2 19.2.17,
Myotus 19.2.0-SNAPSHOT, GuideME 21.1.16. Optional dependencies tested:
Curios 9.5.1+1.21.1, JEI 19.19.3.224, EMI 1.1.22+1.21.1.

## Completed

- `compileJava`: passed against the actual dependencies, including both viewer APIs.
- `runData`: generated three recipes and three recipe advancements; Curios recipe is conditional.
  Final regeneration wrote no changed recipe files.
- Root `:build`: packaged `common` and `neoforge-1.21.1` at 01:26 KST.
  The ordinary `test` task has no sources; behavioral tests run through Minecraft GameTest.
- `runGameTestServer`: all 25 required tests passed with Curios (01:11:51 KST).
- `runGameTestServer -Penable_curios=false`: all 25 test entries passed (01:25:49 KST).
  Four Curios cases are guarded no-ops in this mode; the other 21 run normally.
- `runServer -Penable_curios=false`: reached `Done (3.322s)!` at 01:26:46 KST without
  JEI, EMI or Curios installed. No addon startup errors occurred.
  Console `stop` then saved all dimensions and shut down normally at 01:27:43 KST.
- Inspected the final JAR: eight guide Markdown pages, both languages, nine viewer integration
  class files, three recipes, metadata and the existing access transformer are packaged.
  Development smoke classes and datagen `.cache` files are absent.
- English and Korean localization keys match (20 keys each).

The nine new transfer GameTests cover shaped layout, shapeless recipes, repeated requests,
partial ingredient counts, invalid/stale/closed requests, same-tick card removal, rejected
special recipes, full survival/creative inventories, partial storage insertion, energy,
action-source permissions, disconnected storage, view-cell filters and locked player slots.
All call the real server transfer service and check actual grid/inventory state.
The prior 16 tests cover equipment, Curios, crafting consumption and menu cleanup.

## Client and GuideME

The development-only `src/smoke/java` sources are enabled with `-Pclient_smoke=true`.
They open an isolated `run-client/saves/ATM-Smoke` world, originally copied from this project's
smoke server world. A fresh checkout must prepare that test world before using the smoke flag.
Normal builds and normal `runClient` do not include these sources.

| Runtime | Result |
| --- | --- |
| No recipe viewer, Curios present | Eight guide pages rendered; card-to-page item indices and compiled recipes passed. |
| JEI only, Curios present | Shared client preflight and JEI's actual registered transfer handler simulation passed; all eight guide pages rendered (01:21 KST). |
| EMI only, Curios absent | Native EMI plugin discovered and loaded; shared client preflight passed; all eight guide pages rendered, including the missing-Curios recipe fallback (01:21 KST). |
| JEI + EMI, Curios present | Native EMI plugin loaded; shared preflight and eight guide pages passed (01:25 KST). |

Preflight checks cover absent cards, empty sources, three versus four repeated ingredients,
hidden panels, and unchanged inventories during simulation. JEI's universal handler is queried
through its public runtime manager and invoked with `doTransfer=false`.
EMI suppresses JEI callbacks for mods with native EMI plugins; the combined-mode smoke therefore
uses the native EMI path and does not wait for a JEI runtime callback for this mod.
Screenshots and retained logs: `neoforge-1.21.1/build/reports/client-smoke/{none,jei,emi,both}/`.
A Korean crafting-page screenshot was visually inspected.

## Artifact

`neoforge-1.21.1/build/libs/AppliedTerminalModules-1.21.1-0.1.0-SNAPSHOT.jar`

Latest size: 117,906 bytes.
SHA-256: `5CFA064780601AA5BF650ADB83535F67EF46E618602F672B092F0F7E9E7064DB`

Current Myotus dependency: `Myotus-1.21.1-19.2.1-SNAPSHOT.jar`.
SHA-256: `C50ED9EEE32BDFECB42FBF26B0C867C2D2BAD0E10CEE835C0018A7D25F11D2CA`.
This snapshot contains the extensible shared panel API; older snapshots are not supported.

## Remaining boundaries

- No manual end-to-end JEI/EMI button click, EMI supplemental-button placement check, guide G-key
  press, multiplayer packet round-trip, reconnect, or target-modpack validation was performed.
  Server behavior, client simulation, plugin loading and guide rendering are separate evidence.
- Check terminal panels at different GUI scales and with competing addon panels in actual gameplay.
- JEI registration covers exact built-in AE2 menu classes. Existing category-specific handlers take
  precedence; unrelated terminal subclasses need separate registration. EMI's additional module
  button covers standard 118x54 crafting layouts, not arbitrary custom recipe layouts.
- EMI logs untranslated third-party tags; combined JEI/EMI logs duplicate `jei:/...` tag recipes.
  These messages do not name addon recipes and did not prevent the completed smoke checks.
  Dependency refmap/absent-integration warnings also remain.
- Transfers fill one recipe set. No maximum-fill mode, continuous ME replenishment or automatic
  crafting request is implemented. Normal Q is restricted for multi-item outputs; use Ctrl+Q.
- Forge 1.20.1 and NeoForge 26.1.2 remain placeholders and produce no mod JAR.
- No remote publication, Git commit or remote push was performed. Local deployment is recorded above.
