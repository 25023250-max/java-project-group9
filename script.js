const wedding = {
  bride: "Mai",
  groom: "Hòa",
  date: "2026-06-15T17:30:00+07:00",
  dateLong: "Thứ Hai, 15 tháng 6, 2026",
  photos: {
    hero: "assets/wedding-photo.jpg?v=1",
    story: "assets/wedding-photo.jpg?v=1",
    gallery1: "assets/wedding-photo.jpg?v=1",
    gallery2: "assets/wedding-photo.jpg?v=1",
    gallery3: "assets/wedding-photo.jpg?v=1"
  }
};

const isPhotoEditorEnabled = new URLSearchParams(window.location.search).get("edit") === "1";

document.querySelectorAll("[data-bride]").forEach((element) => {
  element.textContent = wedding.bride;
});
document.querySelectorAll("[data-groom]").forEach((element) => {
  element.textContent = wedding.groom;
});
document.querySelectorAll("[data-date-long]").forEach((element) => {
  element.textContent = wedding.dateLong;
});

window.addEventListener("load", () => {
  document.querySelector(".page-loader").classList.add("loaded");
});

const topbar = document.querySelector(".topbar");
const menuToggle = document.querySelector(".menu-toggle");
const navLinks = document.querySelector(".nav-links");

window.addEventListener("scroll", () => {
  topbar.classList.toggle("scrolled", window.scrollY > 40);
}, { passive: true });

menuToggle.addEventListener("click", () => {
  const isOpen = navLinks.classList.toggle("open");
  menuToggle.classList.toggle("active", isOpen);
  menuToggle.setAttribute("aria-expanded", String(isOpen));
});

navLinks.querySelectorAll("a").forEach((link) => {
  link.addEventListener("click", () => {
    navLinks.classList.remove("open");
    menuToggle.classList.remove("active");
    menuToggle.setAttribute("aria-expanded", "false");
  });
});

const revealObserver = new IntersectionObserver((entries) => {
  entries.forEach((entry) => {
    if (entry.isIntersecting) {
      entry.target.classList.add("visible");
      revealObserver.unobserve(entry.target);
    }
  });
}, { threshold: 0.12 });

document.querySelectorAll(".reveal").forEach((element, index) => {
  element.style.transitionDelay = `${Math.min(index % 3, 2) * 90}ms`;
  revealObserver.observe(element);
});

function updateCountdown() {
  const distance = new Date(wedding.date).getTime() - Date.now();
  const safeDistance = Math.max(distance, 0);
  const day = 1000 * 60 * 60 * 24;
  const hour = 1000 * 60 * 60;
  const minute = 1000 * 60;

  document.querySelector("#days").textContent = String(Math.floor(safeDistance / day)).padStart(3, "0");
  document.querySelector("#hours").textContent = String(Math.floor((safeDistance % day) / hour)).padStart(2, "0");
  document.querySelector("#minutes").textContent = String(Math.floor((safeDistance % hour) / minute)).padStart(2, "0");
  document.querySelector("#seconds").textContent = String(Math.floor((safeDistance % minute) / 1000)).padStart(2, "0");
}

updateCountdown();
setInterval(updateCountdown, 1000);

const soundButton = document.querySelector(".sound-button");
let audioContext;
let notesTimer;

soundButton.addEventListener("click", () => {
  if (soundButton.classList.contains("playing")) {
    clearInterval(notesTimer);
    audioContext?.close();
    audioContext = null;
    soundButton.classList.remove("playing");
    soundButton.querySelector(".sound-text").textContent = "Giai điệu của chúng mình";
    return;
  }

  audioContext = new AudioContext();
  const melody = [261.63, 329.63, 392, 329.63, 293.66, 349.23, 440, 392];
  let noteIndex = 0;

  const playNote = () => {
    const oscillator = audioContext.createOscillator();
    const gain = audioContext.createGain();
    oscillator.type = "sine";
    oscillator.frequency.value = melody[noteIndex % melody.length];
    gain.gain.setValueAtTime(0.0001, audioContext.currentTime);
    gain.gain.exponentialRampToValueAtTime(0.035, audioContext.currentTime + 0.08);
    gain.gain.exponentialRampToValueAtTime(0.0001, audioContext.currentTime + 1.1);
    oscillator.connect(gain).connect(audioContext.destination);
    oscillator.start();
    oscillator.stop(audioContext.currentTime + 1.15);
    noteIndex += 1;
  };

  playNote();
  notesTimer = setInterval(playNote, 1200);
  soundButton.classList.add("playing");
  soundButton.querySelector(".sound-text").textContent = "Đang phát · Chạm để dừng";
});

const lightbox = document.querySelector(".lightbox");
const lightboxImage = lightbox.querySelector("img");

document.querySelectorAll(".gallery-item").forEach((item) => {
  item.style.backgroundPosition = item.dataset.position;
  item.addEventListener("click", () => {
    if (isPhotoEditorEnabled) return;
    const source = item.dataset.photoSrc || wedding.photos[item.dataset.photo];
    if (!source) return;
    lightboxImage.src = source;
    lightboxImage.style.setProperty("--lightbox-position", item.dataset.position);
    lightbox.showModal();
  });
});

lightbox.querySelector("button").addEventListener("click", () => lightbox.close());
lightbox.addEventListener("click", (event) => {
  if (event.target === lightbox) lightbox.close();
});

const rsvpForm = document.querySelector("#rsvp-form");
const formStatus = document.querySelector(".form-status");

rsvpForm.addEventListener("submit", (event) => {
  event.preventDefault();
  const response = Object.fromEntries(new FormData(rsvpForm).entries());
  const savedResponses = JSON.parse(localStorage.getItem("wedding-rsvp") || "[]");
  savedResponses.push({ ...response, submittedAt: new Date().toISOString() });
  localStorage.setItem("wedding-rsvp", JSON.stringify(savedResponses));

  formStatus.textContent = response.attendance === "yes"
    ? `Cảm ơn ${response.name}! Chúng mình rất mong được gặp bạn trong ngày vui.`
    : `Cảm ơn ${response.name} đã gửi lời nhắn. Chúng mình sẽ nhớ đến bạn trong ngày đặc biệt.`;
  rsvpForm.reset();
});

const photoObjectUrls = new Map();

function applyPhoto(key, source) {
  const element = document.querySelector(`[data-photo="${key}"]`);
  if (!element) return;

  element.classList.toggle("photo-empty", !source);
  element.style.backgroundImage = source ? `url("${source}")` : "";
  if (element.classList.contains("gallery-item")) {
    if (source) {
      element.dataset.photoSrc = source;
    } else {
      delete element.dataset.photoSrc;
    }
  }
}

Object.entries(wedding.photos).forEach(([key, source]) => applyPhoto(key, source));

function openPhotoDatabase() {
  return new Promise((resolve, reject) => {
    const request = indexedDB.open("wedding-invitation", 1);

    request.onupgradeneeded = () => {
      request.result.createObjectStore("photos");
    };
    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(request.error);
  });
}

async function readSavedPhotos() {
  const database = await openPhotoDatabase();
  const transaction = database.transaction("photos", "readonly");
  const store = transaction.objectStore("photos");

  await Promise.all(Object.keys(wedding.photos).map((key) => new Promise((resolve, reject) => {
    const request = store.get(key);
    request.onsuccess = () => {
      const file = request.result;
      if (file instanceof Blob) {
        const objectUrl = URL.createObjectURL(file);
        photoObjectUrls.set(key, objectUrl);
        applyPhoto(key, objectUrl);
      }
      resolve();
    };
    request.onerror = () => reject(request.error);
  })));

  database.close();
}

async function savePhoto(key, file) {
  const database = await openPhotoDatabase();
  const transaction = database.transaction("photos", "readwrite");
  transaction.objectStore("photos").put(file, key);

  await new Promise((resolve, reject) => {
    transaction.oncomplete = resolve;
    transaction.onerror = () => reject(transaction.error);
  });
  database.close();

  const previousUrl = photoObjectUrls.get(key);
  if (previousUrl) URL.revokeObjectURL(previousUrl);
  const objectUrl = URL.createObjectURL(file);
  photoObjectUrls.set(key, objectUrl);
  applyPhoto(key, objectUrl);
}

async function resetPhotos() {
  const database = await openPhotoDatabase();
  const transaction = database.transaction("photos", "readwrite");
  transaction.objectStore("photos").clear();

  await new Promise((resolve, reject) => {
    transaction.oncomplete = resolve;
    transaction.onerror = () => reject(transaction.error);
  });
  database.close();

  photoObjectUrls.forEach((url) => URL.revokeObjectURL(url));
  photoObjectUrls.clear();
  Object.entries(wedding.photos).forEach(([key, source]) => applyPhoto(key, source));
}

readSavedPhotos().catch(() => {
  // Keep the configured images when browser storage is unavailable.
});

const photoEditorToggle = document.querySelector(".photo-editor-toggle");
const photoEditor = document.querySelector(".photo-editor");
const photoEditorStatus = document.querySelector(".photo-editor-status");
const directPhotoInput = document.querySelector(".direct-photo-input");
let directPhotoKey = "";

if (isPhotoEditorEnabled) {
  document.body.classList.add("photo-editing");
  photoEditorToggle.hidden = false;

  document.querySelectorAll("[data-photo]").forEach((photo) => {
    photo.setAttribute("title", "Bấm để chọn hoặc thay ảnh");
    photo.addEventListener("click", () => {
      directPhotoKey = photo.dataset.photo;
      directPhotoInput.click();
    });
  });
}

photoEditorToggle.addEventListener("click", () => photoEditor.showModal());
photoEditor.querySelector(".photo-editor-close").addEventListener("click", () => photoEditor.close());

photoEditor.querySelectorAll("[data-photo-picker]").forEach((button) => {
  button.addEventListener("click", () => {
    const input = photoEditor.querySelector(
      `[data-photo-input="${button.dataset.photoPicker}"]`
    );
    input.click();
  });
});

photoEditor.querySelectorAll("[data-photo-input]").forEach((input) => {
  input.addEventListener("change", async () => {
    const file = input.files[0];
    if (!file) return;

    if (!file.type.startsWith("image/")) {
      photoEditorStatus.textContent = "Vui lòng chọn đúng định dạng ảnh.";
      return;
    }

    if (file.size > 5 * 1024 * 1024) {
      photoEditorStatus.textContent = "Ảnh vượt quá 5 MB. Vui lòng chọn ảnh nhẹ hơn.";
      input.value = "";
      return;
    }

    photoEditorStatus.textContent = "Đang lưu ảnh...";
    try {
      await savePhoto(input.dataset.photoInput, file);
      photoEditorStatus.textContent = "Đã lưu ảnh trên thiết bị này.";
    } catch {
      photoEditorStatus.textContent = "Không thể lưu ảnh. Hãy thử mở trang bằng web server cục bộ.";
    }
    input.value = "";
  });
});

directPhotoInput.addEventListener("change", async () => {
  const file = directPhotoInput.files[0];
  if (!file || !directPhotoKey) return;

  if (!file.type.startsWith("image/")) {
    window.alert("Vui lòng chọn đúng định dạng ảnh.");
    directPhotoInput.value = "";
    return;
  }

  if (file.size > 5 * 1024 * 1024) {
    window.alert("Ảnh vượt quá 5 MB. Vui lòng chọn ảnh nhẹ hơn.");
    directPhotoInput.value = "";
    return;
  }

  try {
    await savePhoto(directPhotoKey, file);
  } catch {
    window.alert("Không thể lưu ảnh. Vui lòng thử lại.");
  }

  directPhotoInput.value = "";
  directPhotoKey = "";
});

photoEditor.querySelector(".photo-editor-reset").addEventListener("click", async () => {
    photoEditorStatus.textContent = "Đang xóa ảnh...";
  try {
    await resetPhotos();
    photoEditorStatus.textContent = "Đã xóa toàn bộ ảnh. Bạn có thể chọn ảnh mới.";
  } catch {
    photoEditorStatus.textContent = "Không thể xóa ảnh lúc này.";
  }
});
