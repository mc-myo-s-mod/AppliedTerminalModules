# NeoForge 26.1.2

Minecraft 26.1.2 (NeoForge `26.1.2.97`, Java 25) 타겟의 단독 Gradle `9.2.1` 프로젝트입니다.

## 의존성 및 선택 연동

- 필수: AE2 `26.1.10-beta`, Myotus `26.1.0`, GuideME `26.1.12-beta`
- Curios `15.0.0+26.1.2`, JEI `29.46.0.108`, PF-EMI `N2tHzL14`를 선택적으로 설치할 수 있습니다.
- 상자 모드는 Modrinth Maven에서 받습니다. Ender Storage `2.15.0.197`과 CodeChickenLib `4.8`을 쓰려면 NeoForge `26.1.2.114` 이상이 필요합니다. DimStorage `10.0.2`와 EdivadLib은 기본 NeoForge `26.1.2.97`에서도 동작합니다.
- EnderChests는 26.1.2용 배포본이 없어 연동과 카드 제작법을 비활성화했습니다.
- Accessories: 26.1.2에서는 미지원 (`accessories_module`은 아이템 ID 일관성을 위해 등록되며 `isAvailable() == false`를 반환합니다.)

## 인게임 사용

**엔더 상자 모듈**을 장착하면 각 플레이어의 엔더 상자 27칸을 열 수 있습니다. **Ender Storage**와 **DimStorage**는 각각 전용 카드가 필요합니다. 카드를 들고 해당 상자에 **Shift+우클릭**한 뒤 터미널에 장착하세요. 카드에는 연결한 채널만 저장됩니다. [재료와 접근 권한](../readme/README.ko.md#엔더-상자-카드)을 참고하세요.

- **JEI**의 일반 제작법 전송은 AE2 제작 터미널의 기본 제작칸을 사용합니다. **Alt + 전송 버튼**은 설치하고 표시한 제작 모듈을 채웁니다.
- **PF-EMI**에서는 AE2 제작 터미널에서 일반 클릭과 **Alt + 전송 버튼** 모두 표시 중인 제작 모듈을 채웁니다.
- 전송 버튼을 사용할 수 있는 **석재 절단·대장장이** 제작법은 기본 전송 대상이 없으면 일반 클릭으로 해당 모듈을 채웁니다.
- **Shift + 전송 버튼**으로 최대한 채웁니다. 기본 전송 대신 모듈을 최대한 채우려면 **Shift + Alt + 전송 버튼**을 누르세요. 결과는 모듈에서 직접 꺼냅니다.

[공통 전송 규칙](../README.md#jei--emi--pf-emi)을 참고하세요.

## 실행 명령

`neoforge-26.1.2` 디렉터리에서 단독 Gradle 래퍼(Java 25)로 실행합니다:

```text
cmd.exe /c "gradlew.bat compileJava compileGameTestJava --no-configuration-cache --console=plain"
cmd.exe /c "gradlew.bat runData build --no-configuration-cache --console=plain"
cmd.exe /c "gradlew.bat runGameTestServer --no-configuration-cache --console=plain"
cmd.exe /c "gradlew.bat runClient -Precipe_viewer=jei --no-configuration-cache --console=plain"
cmd.exe /c "gradlew.bat runClient -Precipe_viewer=emi --no-configuration-cache --console=plain"
cmd.exe /c "gradlew.bat runServer --no-configuration-cache --console=plain"
```

상자 모드를 개발 환경에 추가할 때는 `-Penable_ender_storage=true`와 `-Penable_dim_storage=true`를 각각 지정하세요. Ender Storage를 켜면 개발용 NeoForge 버전이 `26.1.2.114`로 바뀝니다.

결과 JAR은 `neoforge-26.1.2/build/libs/`에 생성됩니다.
