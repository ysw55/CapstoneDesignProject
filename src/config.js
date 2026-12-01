// 백엔드 API 주소. 빌드 모드별 .env 파일의 VITE_API_BASE_URL 로 지정
//   개발(npm run dev)  : .env.development → 비움 = 같은 출처 /api → Vite 프록시가 백엔드(8081)로 전달
//   배포(npm run build): .env.production  → 비워 두면 같은 도메인의 /api 로 요청 (리버스 프록시)
export const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL ?? '').replace(/\/$/, '');

// 신용카드 결제 방식
//   demo(기본): 시연용 모의 결제 — 실제 승인 없이 주문 저장 후 영수증 (전시회용)
//   toss      : 토스페이먼츠 테스트 결제창으로 이동 후 승인
export const PAYMENT_MODE = import.meta.env.VITE_PAYMENT_MODE === 'toss' ? 'toss' : 'demo';

// 토스 클라이언트 키 (toss 모드에서만 사용, 코드에 하드코딩하지 않음).
// 백엔드/Vercel 의 TOSS_SECRET_KEY 와 같은 상점의 키여야 함
export const TOSS_CLIENT_KEY = import.meta.env.VITE_TOSS_CLIENT_KEY || '';
