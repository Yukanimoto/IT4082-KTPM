BLUEMOON MANAGEMENT - BAN NHE

Da loai bo node_modules, dist, target va cac file log/cache co the tao lai.
Ma nguon, package-lock.json, pom.xml, Dockerfile, docker-compose.yml va database duoc giu lai.

CHAY NHE HON (khuyen nghi neu may yeu)
1. Mo Docker Desktop va doi Docker Engine khoi dong.
2. Tai thu muc BlueMoon-Management, mo PowerShell:
   docker compose up -d mysql
3. Terminal thu nhat:
   cd backend
   .\mvnw.cmd spring-boot:run
   (Can JDK 17 tro len.)
4. Terminal thu hai:
   cd frontend
   npm ci
   npm run dev
   (Can Node.js tuong thich Vite 8: Node 20.19+ hoac 22.12+.)

Website: http://localhost:5173
Backend: http://localhost:8080/api

LUU Y
- Lan dau van can tai dependency frontend (npm ci), dependency Maven va image MySQL.
- Neu muon chay ca 3 dich vu bang Docker: docker compose up --build
- Khong xoa package-lock.json; file nay khoa phien ban dependency.
