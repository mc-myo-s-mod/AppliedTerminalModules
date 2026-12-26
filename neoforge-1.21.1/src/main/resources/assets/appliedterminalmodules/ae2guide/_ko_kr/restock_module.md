---
navigation:
  parent: index.md
  title: 보급 모듈
  icon: appliedterminalmodules:restock_module
  position: 100
categories:
  - applied terminal modules
item_ids:
  - appliedterminalmodules:restock_module
---

# 보급 모듈

<ItemImage id="appliedterminalmodules:restock_module" scale={3} />

[터미널 카드 슬롯](index.md)에 카드를 설치하세요. 카드에 저장되는 9개의 고스트 슬롯에 아이템 견본과 목표 수량을 설정합니다.

## 목표 설정

커서에 아이템을 들고 고스트 슬롯을 왼쪽 클릭하면 아이템과 구성 요소를 견본으로 복사합니다. 커서의 아이템은 소모되지 않습니다. 빈손으로 설정된 슬롯을 왼쪽 클릭하면 선택하고, 오른쪽 클릭하면 비웁니다. **+ / −** 버튼이나 마우스 휠로 목표 수량을 조정하세요. Shift를 누르지 않으면 1개씩, 누르면 64개씩 바뀝니다. 새 목표는 커서 스택 수량으로 시작하며 1~2,304개로 설정할 수 있습니다.

목표는 아이템 구성 요소까지 정확히 일치해야 합니다. 여러 슬롯이 완전히 같은 아이템을 목표로 하면 수량을 합산하지 않고 가장 큰 목표를 적용합니다. 현재 수량은 잠긴 슬롯의 아이템도 포함해 주 인벤토리와 핫바에서 셉니다. 잠긴 슬롯은 변경하지 않습니다.

설정이 중첩되어 저장되는 것을 막기 위해 보급 카드는 견본으로 등록할 수 없습니다.

## 보충

**보충**을 누르면 목표에 필요한 수량만 ME 저장소에서 가져와 주 인벤토리와 핫바의 빈 공간에 넣습니다. 터미널 연결, 네트워크 전력, 저장 권한과 뷰 필터를 따릅니다. 목표 달성, ME 재고 부족 또는 인벤토리 공간 부족 시 멈춥니다. 초과 아이템은 꺼내지 않으며 자동 제작을 요청하거나 백그라운드에서 실행하지 않습니다.

## 제작법

AE2 고급 카드, 호퍼, AE2 계산 프로세서를 사용하는 조합 순서가 없는 제작법입니다.

<Recipe id="appliedterminalmodules:restock_module" />
