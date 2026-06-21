import cv2
import time
import requests
from datetime import datetime, timezone
from ultralytics import YOLO

model = YOLO("yolov8n.pt")
stream_url = "http://10.0.0.12:8090/?action=stream"
cap = cv2.VideoCapture(stream_url)
TOKEN = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhZG1pbiIsImlhdCI6MTc4MjA0NjgwNywiZXhwIjoxNzgyMTMzMjA3fQ.Ip3o7IsthTRw_9caxnoBAkeMEY6Q9bSK2yGersRHDgc"

if not cap.isOpened():
    print("Could not open stream")
    exit(1)

BACKEND_URL = "http://localhost:8082/api/events"
CAMERA_ID = "cam1"
CONFIDENCE_THRESHOLD = 0.5
LINGER_SECONDS = 10
GRACE_PERIOD_SECONDS = 5
WATCHED_CLASSES = {"person", "car", "truck", "motorcycle", "bicycle"}

presence = {}


def send_event(object_class, event_type, confidence=None, duration_seconds=None):
    payload = {
        "cameraId": CAMERA_ID,
        "objectClass": object_class,
        "eventType": event_type,
        "occurredAt": datetime.now(timezone.utc).isoformat(),
        "confidence": confidence,
        "durationSeconds": duration_seconds,
    }
    try:
        response = requests.post(
            BACKEND_URL,
            json=payload,
            headers={"Authorization": f"Bearer {TOKEN}"},
            timeout=2,
        )
        print(f"Sent: {event_type} {object_class} -> {response.status_code}")
    except requests.RequestException as e:
        print(f"Failed to send event: {e}")


print("Stream opened. Running detection, press Ctrl+C to stop.")

while True:
    ret, frame = cap.read()
    if not ret:
        print("Failed to read frame")
        continue

    now = time.time()
    results = model(frame, verbose=False)

    seen_this_frame = set()

    for result in results:
        for box in result.boxes:
            cls_id = int(box.cls[0])
            label = model.names[cls_id]
            confidence = float(box.conf[0])

            if label not in WATCHED_CLASSES or confidence < CONFIDENCE_THRESHOLD:
                continue

            seen_this_frame.add(label)

            if label not in presence:
                presence[label] = {
                    "first_seen": now,
                    "last_seen": now,
                    "lingering_fired": False,
                }
                send_event(label, "appeared", confidence=confidence)
            else:
                presence[label]["last_seen"] = now
                duration = now - presence[label]["first_seen"]
                if duration >= LINGER_SECONDS and not presence[label]["lingering_fired"]:
                    presence[label]["lingering_fired"] = True
                    send_event(
                        label,
                        "lingering",
                        confidence=confidence,
                        duration_seconds=int(duration),
                    )

    gone = [label for label in presence if label not in seen_this_frame]
    for label in gone:
        if now - presence[label]["last_seen"] > GRACE_PERIOD_SECONDS:
            total_duration = int(
                presence[label]["last_seen"] - presence[label]["first_seen"]
            )
            send_event(label, "left", duration_seconds=total_duration)
            del presence[label]
