-- 말말카페 초기 메뉴 데이터 (42개)
-- 출처: 원본 로컬 DB malmal_db.menu(30개, DataInitializer.java와 동일)
--     + 이후 프론트에 추가된 12개(src/data.js 메뉴·음성 별칭, public/images 파일로 확인)
-- 옵션(온도/얼음/당도/펄/샷)은 원래부터 DB가 아닌 프론트 src/data.js 의 optionOptions 에 정의됨
-- [Flyway 마이그레이션 V2] 백엔드 기동 시 자동 적용, DB당 1회만 실행됨
-- 이미 메뉴가 있는 DB에 적용돼도 이름·가격·이미지 등만 맞추고 재고(stock)는 유지함
-- ※ 한 번 적용된 마이그레이션 파일은 수정 금지 → 메뉴 변경은 V3__설명.sql 처럼 새 파일로 추가

INSERT INTO menu (id, name, price, type, img, category, component_names, stock) VALUES
-- 세트
(101, '말말 세트 (아메리카노+베이글)',          7000, 'HOT',  '/images/malmalmonring.png',        'set',       '카페 아메리카노,플레인 베이글', 50),
(102, '말말 디저트 세트 (라떼+치즈케이크)',     11000, 'BOTH', '/images/malmaldesert.png',         'set',       '카페 라떼,번트 치즈 케이크',    50),
(103, '말말 시그니처 세트 (아인슈페너+마카롱)',  8500, 'ICE',  '/images/malmalsigniture.png',      'set',       '말말 아인슈페너,블루베리 마카롱', 50),
-- 시그니처
(201, '말말 아인슈페너',      6500, 'ICE',  '/images/malmaleinspanner.png',     'signature', NULL, 50),
(202, '말말 흑임자 샷 라떼',  6800, 'ICE',  '/images/malmalblacksesame.png',    'signature', NULL, 50),
(203, '말말 레드 크림슨 티',  6000, 'BOTH', '/images/malmalred.png',            'signature', NULL, 50),
-- 커피
(1,  '카페 아메리카노',  4500, 'BOTH', '/images/americano.png',    'caffeine', NULL, 50),
(2,  '카페 라떼',        5000, 'BOTH', '/images/latte.png',        'caffeine', NULL, 50),
(3,  '바닐라 라떼',      5500, 'BOTH', '/images/vanillalatte.png', 'caffeine', NULL, 50),
(4,  '카라멜 마끼아또',  5900, 'BOTH', '/images/caramel.png',      'caffeine', NULL, 50),
(5,  '콜드 브루',        4900, 'ICE',  '/images/coldbrew.png',     'caffeine', NULL, 50),
(6,  '에스프레소',       3000, 'HOT',  '/images/espreso.png',      'caffeine', NULL, 50),
(7,  '카푸치노',         5000, 'HOT',  '/images/cafucino.png',     'caffeine', NULL, 50),
(8,  '돌체 라떼',        5900, 'ICE',  '/images/dolcelatte.png',   'caffeine', NULL, 50),
-- 논커피
(9,  '시그니처 초콜릿',       5700, 'BOTH', '/images/signiturechoco.png',   'noncoffee', NULL, 50),
(10, '제주 유기농 말차 라떼', 6100, 'BOTH', '/images/matchalatte.png',      'noncoffee', NULL, 50),
(11, '딸기 라떼',             6500, 'ICE',  '/images/strawberrylatte.png',  'noncoffee', NULL, 50),
(12, '고구마 라떼',           5500, 'HOT',  '/images/gogumalatte.png',      'noncoffee', NULL, 50),
(30, '민트 초코 라떼',        6200, 'BOTH', '/images/mint_choco_latte.png', 'noncoffee', NULL, 50),
(31, '토피넛 라떼',           6500, 'BOTH', '/images/toffee_nut_latte.png', 'noncoffee', NULL, 50),
-- 에이드
(13, '피치 딸기 에이드', 5700, 'ICE', '/images/peachstrawberrypizio.png', 'ade', NULL, 50),
(14, '쿨 라임 에이드',   5900, 'ICE', '/images/coollimepizio.png',        'ade', NULL, 50),
(15, '청포도 에이드',    5500, 'ICE', '/images/grapeade.png',             'ade', NULL, 50),
(16, '자몽 에이드',      5500, 'ICE', '/images/grapefruitade.png',        'ade', NULL, 50),
(32, '레몬 에이드',      5500, 'ICE', '/images/lemon_ade.png',            'ade', NULL, 50),
(33, '블루레몬 에이드',  5800, 'ICE', '/images/blue_lemon_ade.png',       'ade', NULL, 50),
-- 디저트
(17, '번트 치즈 케이크',    6900, 'NONE', '/images/buntcheesecake.png',   'dessert', NULL, 50),
(18, '마스카포네 티라미수', 7000, 'NONE', '/images/tiramisu.png',         'dessert', NULL, 50),
(19, '클래식 스콘',         3500, 'NONE', '/images/classicscone.png',     'dessert', NULL, 50),
(20, '블루베리 마카롱',     3000, 'NONE', '/images/blueberrymacaron.png', 'dessert', NULL, 50),
(21, '버터 크루아상',       4900, 'NONE', '/images/buttercroissant.png',  'dessert', NULL, 50),
(22, '어니언 베이글',       3500, 'NONE', '/images/unionbagel.png',       'dessert', NULL, 50),
(23, '에그 샌드위치',       5900, 'NONE', '/images/eggsandwich.png',      'dessert', NULL, 50),
(24, '생크림 카스텔라',     4500, 'NONE', '/images/castella.png',         'dessert', NULL, 50),
(29, '두바이 쫀득 쿠키',    5000, 'NONE', '/images/dubai.png',            'dessert', NULL, 50),
-- 말말 세트의 구성품. 원본 DataInitializer에서도 전용 이미지 없이 스콘 이미지를 임시로 공유했음
(36, '플레인 베이글',       3500, 'NONE', '/images/classicscone.png',     'dessert', NULL, 50),
-- 티
(25, '자몽 허니 블랙 티',  5700, 'BOTH', '/images/grapefruitblacktea.png', 'tea', NULL, 50),
(26, '유자 민트 티',       5900, 'BOTH', '/images/yujaminttea.png',        'tea', NULL, 50),
(27, '로얄 밀크티',        5500, 'BOTH', '/images/royalmilktea.png',       'tea', NULL, 50),
(28, '캐모마일 블렌드 티', 4500, 'BOTH', '/images/chamomiletea.png',       'tea', NULL, 50),
(34, '얼그레이 티',        4800, 'BOTH', '/images/earl_grey_tea.png',      'tea', NULL, 50),
(35, '페퍼민트 티',        4500, 'BOTH', '/images/peppermint_tea.png',     'tea', NULL, 50)
AS new
ON DUPLICATE KEY UPDATE
    name            = new.name,
    price           = new.price,
    type            = new.type,
    img             = new.img,
    category        = new.category,
    component_names = new.component_names;
