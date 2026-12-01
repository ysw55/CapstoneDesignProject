import fs from 'node:fs'
import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import basicSsl from '@vitejs/plugin-basic-ssl'

// 백엔드(Spring Boot) 주소. 개발 서버가 /api 요청을 여기로 대신 전달(프록시)
const BACKEND_URL = process.env.BACKEND_URL || 'http://localhost:8081'

// 로컬 신뢰 인증서 (mkcert 로 생성, git 에 올라가지 않음: .gitignore 의 *.pem)
//   생성: 프로젝트 루트에서  mkcert -install  →  mkcert localhost 127.0.0.1 ::1
//   파일이 없는 PC(팀원 등)에서는 basicSsl 자체 서명 인증서로 자동 대체 (브라우저 경고만 뜸)
const MKCERT_CERT = './localhost+2.pem'
const MKCERT_KEY = './localhost+2-key.pem'
const hasMkcert = fs.existsSync(MKCERT_CERT) && fs.existsSync(MKCERT_KEY)

// https://vite.dev/config/
export default defineConfig({
  plugins: [
    react(),
    // mkcert 인증서가 없을 때만 자체 서명 인증서 사용
    ...(hasMkcert ? [] : [basicSsl({ name: 'malmal-kiosk-dev' })]),
  ],
  server: {
    // https: mkcert 인증서(신뢰됨, 경고 없음). 없으면 basicSsl 플러그인이 자동 설정
    ...(hasMkcert && {
      https: {
        key: fs.readFileSync(MKCERT_KEY),
        cert: fs.readFileSync(MKCERT_CERT),
      },
    }),
    host: true,       // 0.0.0.0 바인딩 → 같은 네트워크의 태블릿·폰에서 https://<PC IP>:5173 접속
    port: 5173,
    // 브라우저는 https://<개발서버>/api 로만 요청 → Mixed Content 차단 없음, 백엔드는 http 그대로
    proxy: {
      '/api': {
        target: BACKEND_URL,
        changeOrigin: true,
      },
    },
  },
  preview: {
    host: true,
    proxy: {
      '/api': {
        target: BACKEND_URL,
        changeOrigin: true,
      },
    },
  },
})
