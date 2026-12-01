# BlueMoon Management

## Run the application on Windows

Install and start [Docker Desktop](https://www.docker.com/products/docker-desktop/) once. You do not need to install Java, Node.js, Maven, or MySQL separately.

Then either:

- Double-click `start.bat`; or
- Open a terminal in this folder and run:

  ```powershell
  docker compose up --build
  ```

The first run downloads the required images and builds the application, so it may take a few minutes. When the services start, open **http://localhost:5174**. The containers run in the background, so you can close the terminal or VS Code without stopping the app.

After the containers have been started once, Docker Desktop will automatically restart them when it starts. To stop the application and disable that automatic restart, run `docker compose down` in this folder. To start it manually again, run `start.bat` or `docker compose up -d`.

The database and sample data are initialized automatically the first time the database volume is created. The database is kept when you stop the application. To remove the database and its data as well, run `docker compose down --volumes`.

The default database password in `compose.yaml` is for local development only. Do not use it for a public deployment.

The app uses host ports `8081` and `5174` to avoid conflicting with the usual local backend and frontend ports. If either is already in use, create a `.env` file next to `compose.yaml` with:

```dotenv
BACKEND_PORT=8082
FRONTEND_PORT=5175
VITE_API_URL=http://localhost:8082/api
```

Then run `docker compose up --build` again and open **http://localhost:5175**.
