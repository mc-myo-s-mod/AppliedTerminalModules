# Forge 1.20.1

Minecraft 1.20.1 (Forge `47.4.17`, Java 17) 타겟 모듈입니다.

## 의존성 및 선택 연동

- 필수: AE2 `15.4.10`, Myotus `15.2.0`, GuideME `20.1.15`
- 선택: Curios `5.14.1+1.20.1`, JEI `15.71.0.223`, EMI `1.1.22+1.20.1`
- Accessories: 1.20.1에서는 미지원 (`accessories_module`은 아이템 ID 일관성을 위해 등록되며 `isAvailable() == false`를 반환합니다.)
- EnderChests `1.20.1-1.4`, Ender Storage `2.11.0.188`, DimStorage `8.0.1`도 각각 선택해서 사용할 수 있습니다. 개발 환경에서는 Modrinth Maven으로 해당 모드와 필수 라이브러리를 받습니다.

## 인게임 사용

바닐라 **엔더 상자 모듈**은 바로 장착하세요. 외부 모드용 카드는 해당 상자에 **Shift+우클릭**해서 채널을 연결한 뒤 장착하세요. [카드별 제작법과 접근 권한](../readme/README.ko.md#엔더-상자-카드)을 참고하세요.

AE2 제작 터미널에서 JEI와 EMI의 일반 제작법 전송은 AE2 제작칸을 사용합니다. **Alt + 전송 버튼**을 누르면 설치하고 표시한 모듈로 보냅니다. 기본 전송 대상이 없는 석재 절단·대장장이 제작법은 일반 클릭으로 해당 모듈을 채울 수 있습니다. 모듈을 최대한 채우려면 **Shift**를 함께 누르세요.

EMI의 `show-recipe-decorators` 옵션은 표준 제작법에 모듈 카드 버튼을 표시합니다. 설정 탭을 다녀와도 석재 절단·베틀의 선택지가 유지됩니다. [전송 수량과 공통 조작](../README.md#jei--emi--pf-emi)을 참고하세요.

## 실행 명령

저장소 루트에서 실행합니다:

```text
cmd.exe /c "gradlew.bat :forge-1.20.1:compileJava :forge-1.20.1:compileGameTestJava --console=plain"
cmd.exe /c "gradlew.bat :forge-1.20.1:runData :forge-1.20.1:build --console=plain"
cmd.exe /c "gradlew.bat :forge-1.20.1:runGameTestServer --console=plain"
cmd.exe /c "gradlew.bat :forge-1.20.1:runClient --console=plain"
cmd.exe /c "gradlew.bat :forge-1.20.1:runServer --console=plain"
```

결과 JAR은 `forge-1.20.1/build/libs/`에 생성됩니다.
