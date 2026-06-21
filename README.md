# Camera Watchdog

A self-hosted camera monitoring system that watches your own property and tells you what's actually worth knowing — not just "something moved," but "a person has been standing by your door for 10 seconds" versus "a car just drove past."

> **Status:** Working v1. Single camera tested, JWT auth and the full detection-to-dashboard pipeline confirmed working end to end. See [Known limitations](#known-limitations).

## Screenshots

![Login](docs/login.png)
![Live event feed](docs/dash.png)

## Why this exists

Most home camera setups give you either nothing (a live feed nobody actually watches) or everything (hours of footage you'd have to scrub through after the fact). This sits in between: a small computer vision service watches the feed, decides what's actually worth flagging, and logs it as a structured event you can glance at later.

It started as a way to learn Spring Boot properly while building something I'd actually use on my own homelab — two USB cameras, a Python detection service, and a Java backend that I'd never normally reach for, but wanted to get good at.

## How it works

A Python service pulls frames from a camera stream and runs object detection (YOLOv8) on each one. Instead of treating every detection as its own event, it tracks presence over time — when something first appears, whether it sticks around long enough to count as "lingering" (10+ seconds by default), and when it leaves. Those state changes get sent to a Spring Boot backend, which stores them in PostgreSQL and serves them through a JWT-protected REST API. A React dashboard polls that API and shows a live feed of what's been seen.

No video is stored or streamed to the backend — only small JSON events. That's a deliberate choice: if all you actually care about is "was someone at my door," you don't need to store and serve raw video to answer that.
```
[USB Camera] → mjpg-streamer (exposes camera as MJPEG stream over HTTP)
                          ↓
              Python service: YOLOv8 detection + presence state machine
                          ↓ (POSTs JSON events with JWT auth)
              Spring Boot backend → PostgreSQL
                          ↓
              React dashboard (live event feed)
```
React dashboard (live event feed)

## Stack

- **Detection**: Python, OpenCV, Ultralytics YOLOv8
- **Backend**: Java, Spring Boot, Spring Security (JWT), Spring Data JPA
- **Database**: PostgreSQL
- **Frontend**: React, Vite
- **Camera streaming**: mjpg-streamer

## Setup

### Prerequisites

- A USB camera and a Linux machine to plug it into (can be a Raspberry Pi, an old PC, whatever you have)
- Java 21+ and Maven
- Python 3.10+
- PostgreSQL 14+
- Node.js 18+

### 1. Camera stream

Install and run mjpg-streamer on the machine with the camera attached:

```bash
sudo apt install cmake libjpeg-dev -y
git clone https://github.com/jacksonliam/mjpg-streamer.git
cd mjpg-streamer/mjpg-streamer-experimental
make
sudo make install
```

Find your camera device:
```bash
ls /dev/video*
```

Run the stream (adjust the device path if needed):
```bash
mjpg_streamer -i "input_uvc.so -d /dev/video0 -r 640x480 -f 15" -o "output_http.so -p 8090"
```

To run this permanently in the background, set it up as a systemd service — see `docs/mjpg-streamer.service.example` for a ready-to-use unit file.


To run the camera stream permanently in the background:

```bash
sudo cp docs/mjpg-streamer.service.example /etc/systemd/system/camera-stream.service
sudo nano /etc/systemd/system/camera-stream.service  # replace YOUR_USERNAME with your actual user
sudo systemctl daemon-reload
sudo systemctl enable camera-stream
sudo systemctl start camera-stream
```

### 2. Database

```bash
sudo -u postgres psql -c "CREATE USER camerawatchdog WITH PASSWORD 'yourpassword';"
sudo -u postgres psql -c "CREATE DATABASE camerawatchdog OWNER camerawatchdog;"
```

### 3. Backend

```bash
cd backend
cp .env.example .env
# edit .env with your real database password, a generated JWT secret, and your chosen login credentials
openssl rand -hex 32  # use this output as JWT_SECRET
chmod +x run.sh
./run.sh
```

The backend runs on port 8082 by default.

### 4. Detector

```bash
cd detector
python3 -m venv venv
source venv/bin/activate
pip install ultralytics opencv-python requests python-dotenv
cp .env.example .env
# edit .env with your camera stream URL and backend login credentials
python test_detect.py
```

### 5. Frontend

```bash
cd frontend
npm install
npm run dev -- --host
```

Open the printed URL in your browser and log in with the credentials you set in the backend's `.env`.

## Configuration

Detection sensitivity and timing are adjustable at the top of `detector/test_detect.py`:

- `CONFIDENCE_THRESHOLD` — how confident YOLO needs to be before counting a detection (default 0.5)
- `LINGER_SECONDS` — how long something needs to be continuously present to count as lingering (default 10)
- `GRACE_PERIOD_SECONDS` — how long to wait before declaring something "left" after it's no longer detected, to smooth over the occasional missed frame (default 5)
- `WATCHED_CLASSES` — which object types to track (default: person, car, truck, motorcycle, bicycle)

## Known limitations

- JWT tokens expire after 24 hours with no automatic refresh — the detector logs in fresh on startup, but a long-running session would eventually need a restart
- No image snapshots are saved with events in this version — just metadata (what, when, how long, confidence)
- Tested with one camera; the architecture supports multiple via the `cameraId` field, but multi-camera setup isn't documented yet
- Uses JPA's automatic schema generation rather than hand-written migrations, a deliberate tradeoff for faster iteration on a project this size

## A note on privacy

This is built to monitor property you own or have permission to monitor. It only stores detection metadata, not video or images. If you're setting this up yourself, be mindful of anyone who might be recorded without expecting it — neighbors, shared spaces, visitors — same consideration as any home security camera.

## License

MIT — see [LICENSE](LICENSE).