# Applied Terminal Modules

[English](../README.md) · [모듈](#모듈) · [엔더 상자 카드](#엔더-상자-카드) · [제작법 전송](#jei--emi--pf-emi) · [개발](#개발)

Applied Terminal Modules는 Myotus의 터미널 모듈 API를 사용하는 Applied Energistics 2 애드온입니다. ME 제작 터미널에 재료를 그대로 둔 채 옆에 띄운 제작 모듈에서 부족한 판자를 만들 수 있습니다. 현재 소스에는 지원 버전과 선택 연동을 합쳐 모듈 16종이 있습니다.

![ME 제작 터미널 양쪽에 모듈 12개를 배치한 화면](applied_terminal_modules_ingame.png)

*Curios와 Accessories를 포함해 패널 12개를 배치한 이전 NeoForge 1.21.1 화면입니다. 터미널에 장착할 수 있는 카드 수는 서버의 Myotus 설정에 따라 달라집니다.*

## 첫 모듈 장착하기

클라이언트와 서버 양쪽에 같은 마인크래프트 버전과 로더에 맞는 Applied Terminal Modules, [Applied Energistics 2](https://modrinth.com/mod/ae2), [Myotus Lib](https://modrinth.com/mod/myotus-lib), [GuideME](https://modrinth.com/mod/guideme)를 설치하세요.

1. 인벤토리 제작칸에서 AE2 **기본 카드**와 **작업대**를 조합해 **제작 모듈**을 만드세요.
2. AE2 터미널 도구 모음에서 **업그레이드 터미널 패널 표시**를 누르세요. 버튼이 숨겨져 있으면 Myotus 설정에서 표시하거나 **업그레이드 터미널 패널 전환** 키를 지정하세요.
3. Myotus 패널의 **카드 슬롯**에 모듈을 넣으세요. 뷰 셀 슬롯이 함께 보이면 카드 열을 사용하세요. 한 터미널에 종류별로 한 장씩 장착할 수 있습니다.
4. 제목 표시줄을 끌어 제작창을 원하는 곳에 놓으세요. 다른 카드의 제작법은 카드 위에 마우스를 올리고 **G**를 길게 누르면 확인할 수 있습니다.

## 프로젝트 구성

| 프로젝트 | 상태 |
| --- | --- |
| `common` | 순수 Java 레이아웃과 테스트, 공유 패널·전송 로직, 공통 리소스 |
| `forge-1.20.1` | Forge 47.4.17 구현 대상, Java 17 |
| `neoforge-1.21.1` | NeoForge 21.1.219 구현 대상, Java 21 |
| `neoforge-26.1.2` | NeoForge 26.1.2.97 단독 Gradle 9 구현 대상, Java 25 |

## 모듈

- **장비 모듈**: 갑옷 4칸과 보조 손 1칸. 실제 플레이어 장비를 사용하며 귀속 저주 등 바닐라 제한을 따릅니다.
- **제작 모듈**: 터미널 옆 3×3 수동 제작창. 같은 터미널을 사용하는 플레이어가 카드의 제작 재료를 공유합니다.
- **Curios 모듈**은 세 버전에서 Curios의 실제 장착 슬롯을 사용합니다. Curios가 설치되어 있고 Accessories의 Curios 호환 레이어가 없을 때 활성화됩니다.
- **석재 절단 모듈**: 바닐라 석재 절단 제작법을 사용합니다.
- **모루 모듈**: 바닐라 모루 규칙과 경험치 레벨 비용을 사용합니다.
- **충전 모듈**: ME 에너지로 AE2 또는 FE 호환 도구를 충전합니다.
- **대장장이 작업대 모듈**: 바닐라 대장장이 제작법과 형판 소모 규칙을 사용합니다.
- **숫돌 모듈**: 바닐라 숫돌 규칙을 따르며 저주 마법은 제거하지 않습니다.
- **Accessories 모듈**은 **NeoForge 1.21.1**에서 Accessories를 설치하면 활성화됩니다. Curios 호환 레이어가 있으면 이 모듈에서 호환 슬롯도 관리합니다. 레이어가 없으면 Curios와 Accessories의 기본 슬롯을 두 모듈에서 각각 관리합니다.
- **보급 모듈**: 카드에 저장되는 9개 아이템 견본별 목표 수량을 설정하고, 버튼을 눌러 주 인벤토리와 핫바를 ME 저장소 재고로 보충합니다. 잠긴 슬롯은 수량 계산에 포함하지만 변경하지 않으며, 초과 인출·자동 제작·백그라운드 보충은 하지 않습니다.
- **베틀 모듈**: 바닐라 규칙에 따라 현수막과 염료를 넣고 무늬를 선택합니다.
- **지도 제작 모듈**: 바닐라 지도 제작대 규칙에 따라 지도를 확대·복제·잠금합니다.

Myotus 터미널 카드 슬롯에 장착합니다. **제작·작업대의 재료와 충전 중인 도구는 카드에 저장됩니다.** 터미널을 닫거나 카드를 빼도 유지되며 같은 카드를 다시 장착하면 이어서 작업할 수 있습니다. 장비와 장신구는 플레이어에게 남습니다.

모든 패널은 Myotus의 이동 애니메이션·가장자리 스냅·겹침 처리를 사용합니다.
각 패널의 제목 표시줄을 드래그하면 패널을 이동할 수 있습니다. 장비는 한 줄에 5칸, Curios와 Accessories는 두 줄에 최대 10칸을 표시합니다. 마우스 휠이나 스크롤바로 나머지 슬롯을 확인하세요.
패널 위치는 클라이언트에 저장되고, Myotus 설정의 **위치 초기화(Reset Positions)**로 자동 배치로 돌아갑니다.
Curios 슬롯 구성이 변경되면 터미널이 닫히며, 다시 열어 변경된 구성을 불러옵니다.

Forge 1.20.1에서는 설정 탭을 열었다가 돌아와도 석재 절단·베틀의 선택지가 유지됩니다.

제작 결과는 한 레시피의 결과 묶음 단위로만 꺼냅니다. Shift 클릭은 인벤토리에 한 묶음 전체가 들어갈 때만
한 번 제작합니다. 여러 개가 나오는 결과를 버릴 때는 Ctrl+Q를 사용합니다(일반 Q는 제한됨).
Myotus가 터미널 주변의 빈 공간에 제작 패널을 배치합니다. 터미널과 도구막대를 피하며 공간이 없으면 숨겨집니다.
이 경우 창을 키우거나 GUI 배율을 낮추세요.

Forge 1.20.1에서 JEI·EMI의 제작법 화면을 보고 돌아온 뒤 석재 절단이나 베틀의 선택지가 보이지 않으면 터미널을 완전히 닫았다가 다시 여세요. 입력 재료는 카드에 남습니다. [검증 기록](../VERIFICATION.md)에서 재현 조건을 확인할 수 있습니다.

## 엔더 상자 카드

![AE2 조합 단말기 왼쪽에 놓인 네 상자 패널과 채널 색상, DimStorage 37번 주파수](ender_chest_modules_ko.png)

AE2 **고급 카드**와 바닐라 **엔더 상자**를 조합해 **엔더 상자 모듈**을 만드세요. 외부 모드의 상자를 쓰려면 엔더 상자 모듈을 하나 더 만들어 해당 AE2 프로세서와 조합하세요. 재료 배치는 자유이며, 업그레이드 제작법은 해당 모드가 설치되어 있어야 사용할 수 있습니다.

| 카드 | 제작 재료 | Forge 1.20.1 | NeoForge 1.21.1 | NeoForge 26.1.2 |
| --- | --- | --- | --- | --- |
| 엔더 상자 | 고급 카드 + 엔더 상자 | 지원 | 지원 | 지원 |
| EnderChests | 엔더 상자 모듈 + 논리 프로세서 | 지원 | 지원 | 미지원 |
| Ender Storage | 엔더 상자 모듈 + 계산 프로세서 | 지원 | 지원 | 지원 |
| DimStorage | 엔더 상자 모듈 + 공학 프로세서 | 지원 | 지원 | 지원 |

표는 현재 소스의 지원 범위입니다. 마인크래프트 26.1.2의 Ender Storage 연동에는 **Ender Storage 2.15.0.197 이상**이 필요합니다. Ender Storage 2.15와 CodeChickenLib 4.8에는 **NeoForge 26.1.2.114 이상**이 필요합니다.

- **바닐라 엔더 상자.** 카드를 Myotus 터미널의 카드 슬롯에 바로 장착하세요. 같은 터미널을 써도 각 플레이어는 자신의 엔더 상자 27칸을 봅니다. 슬롯을 클릭해 아이템을 옮기거나 Shift+클릭으로 인벤토리에 꺼낼 수 있습니다.
- **외부 모드 상자.** 먼저 상자의 주파수와 공개 범위를 설정하세요. 해당 카드를 들고 상자에 **Shift+우클릭**한 뒤 터미널에 장착하세요. 제목줄에서 EnderChests와 Ender Storage는 색상 세 개, DimStorage는 주파수 번호를 확인할 수 있습니다. 슬롯을 클릭해 아이템을 넣고 빼고, 스크롤로 나머지 줄을 확인하세요.
- **접근 권한.** 공개 채널은 해당 모드의 설정이 허용하면 공유됩니다. 개인 채널은 소유자만 사용할 수 있습니다. EnderChests의 팀 채널은 해당 모드에서 팀 접근을 허용한 경우 현재 팀원만 사용할 수 있습니다.
- **채널 변경.** 카드 한 장은 채널 하나를 기억합니다. 상자 설정을 바꿨다면 카드를 꺼내 다시 연결하세요. 카드를 빼도 아이템은 원래 저장소에 남습니다. 채널이 바뀌면 기존 사용자가 새 상자에 잘못 넣거나 꺼내지 않도록 터미널 화면이 닫힙니다. 다시 열어 새 채널을 사용하세요.
- **꺼내기.** 직접 클릭하거나 Shift+클릭하세요. 다른 슬롯에서 더블클릭해도 원격 상자의 아이템은 수거하지 않습니다.

엔더 상자 패널은 단말기 옆 공간에 맞춰 9열, 6열, 4열로 바뀝니다. 4열에서는 두 줄씩 표시합니다. 짧은 제목에 마우스를 올리면 전체 이름이, 채널 표시에 올리면 연결 정보가 보입니다. 나머지 줄은 마우스 휠이나 스크롤바로 확인하세요.

## GuideME 설명서

AE2 설명서의 왼쪽 목차에서 **Applied Terminal Modules** 카테고리를 선택하세요.
목차가 접혀 있다면 화면 왼쪽 가장자리에 마우스를 올리세요.
모든 모듈 설명을 하위 항목과 카테고리 첫 화면의 목록에서 열 수 있습니다.

모듈 카드에 마우스를 올리고 **G를 길게 누르면** AE2 설명서의 해당 모듈 페이지가 열립니다.
한국어·영어로 설치, 사용법, 제작법, 카드에 남는 재료와 버전별 제작법 전송을 설명합니다.
전체 설명서는 `/guidemec ae2:guide open appliedterminalmodules:index.md`로 엽니다.

## JEI / EMI / PF-EMI

제작법의 **+ / 채우기** 버튼은 기본 제작·패턴 전송 기능이 있으면 그 기능을 우선합니다. 모듈에 전송하려면 해당 카드를 설치하고 패널을 표시하세요. **Alt + 전송 버튼**은 해당 ATM 모듈을 지정합니다. 조합 키는 Myotus 설정에서 바꿀 수 있습니다.

| AE2 제작 터미널의 3×3 제작법 | 일반 클릭 | Alt 클릭 |
| --- | --- | --- |
| 1.20.1 JEI / EMI | AE2 제작칸 | 제작 모듈 |
| 1.21.1 JEI | 제작 모듈 | 제작 모듈 |
| 1.21.1 EMI | AE2 제작칸 | 제작 모듈 |
| 26.1.2 JEI | AE2 제작칸 | 제작 모듈 |
| 26.1.2 PF-EMI | 제작 모듈 | 제작 모듈 |

**United Terminal · 1.21.1 JEI**에서는 일반 제작법의 `+`를 누르면 United 제작칸에 재료가 들어갑니다. 이 터미널에 제작·석재 절단·대장장이 모듈을 장착하면 **Alt + 클릭**으로 해당 모듈에 재료를 보낼 수 있습니다. 석재 절단과 대장장이의 `+`는 Myotus 전송 키를 누르고 있을 때 활성화됩니다.

United Terminal의 석재 절단·대장장이 버튼에는 범용 모듈 전송을 지원하는 Myotus 빌드(커밋 `14e6544` 포함)가 필요합니다. 기존 Myotus 19.2.0 배포본에는 이 기능이 없습니다.

뷰어에서 전송할 수 있는 석재 절단·대장장이 제작법은 기본 전송 대상이 없으면 일반 클릭으로 해당 모듈에 들어갑니다. 석재 절단 전송은 요청한 결과물도 선택합니다. 모루·숫돌·베틀·지도 제작은 모듈에서 직접 조작하세요.

1.20.1과 1.21.1의 EMI에서는 `show-recipe-decorators`를 켜면 표준 제작법에 모듈 카드 버튼이 나타납니다. 카드 버튼은 해당 모듈로 바로 전송합니다.

세 버전의 제작·석재 절단·대장장이 모듈 전송은 기본적으로 **제작법 한 세트**를 채웁니다. 재료가 부족하면 있는 것만 옮길 수 있습니다. **Shift + 전송 버튼**을 누르면 재고와 입력 슬롯의 적재 한도 내에서 최대한 채웁니다. 기본 전송 기능이 있는 화면에서 모듈을 최대로 채우려면 **Shift + Alt + 전송 버튼**을 누르세요. 검처럼 겹칠 수 없는 재료는 슬롯에 하나까지만 들어갑니다.

맞는 재료는 유지합니다. 필요한 재료는 ME 저장소에서 먼저 가져온 뒤 주 인벤토리와 핫바에서 가져옵니다. 터미널이 잠근 슬롯은 건드리지 않습니다. 제작법에 맞지 않는 재료는 ME 저장소, 인벤토리 순으로 반환하며, 반환 공간이 없으면 입력 슬롯에 남습니다. 전송은 재료를 채우는 동작입니다. 결과는 모듈에서 직접 꺼내세요.

제작 모듈은 서버에 등록된 3×3 이내의 정형·비정형 제작법을 지원합니다. 부족한 재료를 자동 제작하거나 결과를 꺼낸 뒤 재료를 자동 보충하지 않습니다. 레시피 뷰어는 선택 연동이며, 뷰어 없이도 모듈을 수동으로 사용할 수 있습니다.

각 모듈은 AE2 카드와 해당 작업대 또는 재료를 조합합니다. Curios와 Accessories 모듈의 제작법은 연동을 지원하는 버전에서 해당 모드를 설치해야 사용할 수 있습니다.
한국어와 영어 이름·설명을 제공합니다.

## 선택 연동 지원 범위

엔더 상자 연동은 [엔더 상자 카드](#엔더-상자-카드)의 버전별 지원 표를 참고하세요.

| 선택 모드 | `forge-1.20.1` | `neoforge-1.21.1` | `neoforge-26.1.2` |
| --- | --- | --- | --- |
| Curios | 지원 (`5.14.1+1.20.1`) | 지원 (`9.5.1+1.21.1`) | 지원 (`15.0.0+26.1.2`) |
| Accessories | 미지원 (`accessories_module` 비활성) | 지원 (`1.1.0-beta.53+1.21.1`) | 미지원 (`accessories_module` 비활성) |
| JEI | 지원 (`15.71.0.223`) | 지원 (`19.19.3.224`) | 지원 (`29.46.0.108`) |
| EMI | 지원 (`1.1.22+1.20.1`) | 지원 (`1.1.22+1.21.1`) | PF-EMI 전송 지원 |

`forge-1.20.1`과 `neoforge-26.1.2`에서도 아이템 ID 일관성을 위해 `accessories_module`은 등록되지만 `isAvailable()`가 `false`를 반환합니다.

## 개발

개발 실행에서 상자 모드별로 `-Penable_ender_storage=true`, `-Penable_dim_storage=true`, `-Penable_ender_chests=true`를 선택할 수 있습니다. 기본 실행에는 세 모드가 포함되지 않습니다. 26.1.2에서 Ender Storage를 켜면 개발용 NeoForge도 `.114`로 변경됩니다.

클라이언트와 서버 양쪽에 같은 버전의 모드를 설치하세요. 빌드 시 Gradle이 Maven Central에서 로더에 맞는 `me.myogoo:myotus`를 받습니다.

- **`forge-1.20.1`** (Java 17): Forge 47.4.17, AE2 15.4.10, Myotus `15.2.0`, GuideME 20.1.15
- **`neoforge-1.21.1`** (Java 21): NeoForge 21.1.219, AE2 19.2.17, Myotus `19.2.0`, GuideME 21.1.16
- **`neoforge-26.1.2`** (Java 25, 단독 Gradle 9.2.1): NeoForge 26.1.2.97, AE2 26.1.10-beta, Myotus `26.1.0`, GuideME 26.1.12-beta

### 공통 코드와 모듈 생명주기

- `common/src/main/java`는 Minecraft 의존성이 없는 상수, 격자 계산과 최대 전송 수량 계산을 담습니다. `common/src/test`에서 페이지 경계와 재료 배분을 검사합니다.
- `common/src/minecraft/java`는 세 로더가 각 버전의 Minecraft와 AE2에 맞춰 직접 컴파일하는 패널, 슬롯 의미, 작업대 종류, EMI 전송 처리기, 전송 미리보기와 서버 재료 이동 코드입니다.
- `common/src/mc1201_1211/java`는 1.20.1·1.21.1의 GuiGraphics, EMI 모듈 버튼, 카드 구현을 공유합니다. `common/src/neoforge/java`는 두 NeoForge 버전의 클라이언트 등록과 JEI 전송을 공유합니다.
- 버전별 소스에는 로더, 렌더러, 레시피 표현, 패킷과 서버 검증 등 API가 다른 구현을 둡니다.

`ModulePanels`가 `MyotusAPI.Client.registerTerminalModule`과 `registerTerminalModuleRecipeTransfer`로 카드별 패널과 전송을 등록합니다.
실제 메뉴 슬롯이 있는 패널은 `AbstractSlotTerminalModuleWidget`, 보급 견본 패널은 `AbstractTerminalModuleWidget`을 사용합니다.
Myotus가 패널의 드래그, 스냅, 입력 우선순위와 카드 ID별 위치를 관리합니다. ATM은 ScreenStyle의 상대 좌표로 슬롯과 모듈별 컨트롤을 배치합니다.

최대 전송을 지원하면서 제작·작업대 패킷이 변경됐습니다. 기존 월드를 사용할 때도 클라이언트와 서버의 ATM을 함께 업데이트하고 양쪽에 동일한 Myotus 빌드를 사용하세요.
공통 등록은 `terminalModules().register`, 위젯 생성은 `TerminalModuleContext`, 카드 설정 변경은 서버의 `terminalCards().updateInstalledCard`를 사용합니다.

### 화면 리소스

패널 배치와 클릭 영역은 AE2 `ScreenStyle`이 읽는 `assets/ae2/screens/appliedterminalmodules/`의 JSON에서 정합니다. `base.json`은 공통 버튼과 버전별 `slots.json`을 불러옵니다. 1.21.1과 26.1.2는 AE2의 `guis/crafting.png`와 `guis/pattern_modes.png`에서 슬롯과 화살표를 직접 표시합니다. 각 패널은 배경의 `srcRect`로 크기를 정하고, 메뉴 순서대로 번호를 매긴 `slots`에 아이템 좌표를 지정합니다. `widgets`는 패널 안의 상대 좌표를 사용합니다.

16×16 카드와 패널 PNG는 `assets/appliedterminalmodules/textures/`의 `item`과 `gui`에 있습니다. 1.21.1과 26.1.2는 공통 이미지를 사용하며 1.20.1은 Forge 리소스의 고전적인 카드와 회색 패널을 사용합니다.

루트(`common`, `forge-1.20.1`, `neoforge-1.21.1`)에서 실행:

```text
cmd.exe /c "gradlew.bat build --console=plain"
cmd.exe /c "gradlew.bat :forge-1.20.1:runData :forge-1.20.1:build :forge-1.20.1:runGameTestServer --console=plain"
```

`neoforge-1.21.1` 폴더에서 실행:

```text
cmd.exe /c "gradlew.bat compileJava --console=plain"
cmd.exe /c "gradlew.bat runData build --console=plain"
cmd.exe /c "gradlew.bat runGameTestServer --console=plain"
cmd.exe /c "gradlew.bat runGameTestServer -Penable_curios=true -Penable_accessories=true --console=plain"
cmd.exe /c "gradlew.bat runGameTestServer -Penable_curios=false --console=plain"
cmd.exe /c "gradlew.bat runClient --console=plain"
cmd.exe /c "gradlew.bat runClient -Precipe_viewer=jei --console=plain"
cmd.exe /c "gradlew.bat runClient -Precipe_viewer=emi --console=plain"
cmd.exe /c "gradlew.bat runServer --console=plain"
```

`neoforge-26.1.2` 폴더(단독 Gradle 9 프로젝트, JDK 25)에서 실행:

```text
cmd.exe /c "gradlew.bat compileJava --no-configuration-cache --console=plain"
cmd.exe /c "gradlew.bat runData build --no-configuration-cache --console=plain"
cmd.exe /c "gradlew.bat runGameTestServer --no-configuration-cache --console=plain"
cmd.exe /c "gradlew.bat runClient -Precipe_viewer=jei --no-configuration-cache --console=plain"
cmd.exe /c "gradlew.bat runClient -Precipe_viewer=emi --no-configuration-cache --console=plain"
```

결과 JAR은 각 버전 폴더의 `build/libs/`에 생성됩니다.
루트 `build`는 Gradle 8 프로젝트인 `common`, `forge-1.20.1`, `neoforge-1.21.1`을 빌드하며, `neoforge-26.1.2`는 Gradle 9 래퍼로 개별 빌드·검증합니다.
1.21.1 개발 실행의 선택 연동은 `-Penable_curios=false`와 `-Penable_accessories=true`로 제어하며, 1.21.1의 `recipe_viewer` 값은 `none|jei|emi|both`입니다.

이전 인게임 테스트는 [검증 기록](../VERIFICATION.md)에서 확인할 수 있습니다. 빌드 관련 세부 사항은 [forge-1.20.1/README.md](../forge-1.20.1/README.md), [neoforge-1.21.1/README.md](../neoforge-1.21.1/README.md), [neoforge-26.1.2/README.md](../neoforge-26.1.2/README.md)를 참고하세요.
