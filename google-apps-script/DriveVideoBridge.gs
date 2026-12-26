/**
 * MIT Sir's Anadkat Academy — Single Shared Google Drive Video Bridge
 *
 * ONE-TIME SETUP (2 minutes, no PC / no Firebase CLI needed):
 * 1. Sign into the Google account that has your 5 TB Drive storage.
 * 2. Go to https://script.google.com -> New project.
 * 3. Paste this entire file into Code.gs and save.
 * 4. Click Project Settings (gear icon) -> Script Properties -> Add script property:
 *      Property: BRIDGE_SECRET
 *      Value:    (paste the secret generated inside Admin -> Doubts Inbox -> Drive Setup)
 * 5. Also click Services (+) -> Add "Drive API" (v3), OR keep the fetch calls below (works with Drive API v3 enabled).
 * 6. Click Deploy -> New deployment -> Select type: Web app
 *      - Execute as: Me (your 5 TB account)
 *      - Who has access: Anyone
 * 7. Authorize once when Google asks, then copy the Web App URL (starts with https://script.google.com/macros/s/...)
 * 8. Paste that URL + secret into the Android app: Admin -> Doubts Inbox -> Drive Setup -> Test & Save.
 *
 * Teachers will NEVER be asked to connect their own Google Drive!
 * All videos go directly to this single 5 TB Drive via one-time resumable upload sessions
 * (supports videos up to 500 MB — bypasses Apps Script's 50 MB body limit), and NO OAuth token
 * or password ever leaves Google's server.
 */

const FOLDER_NAME = "Anadkat Academy Doubt Videos";

function jsonOut(obj) {
  return ContentService.createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}

function getOrCreateFolderId() {
  const existing = DriveApp.getFoldersByName(FOLDER_NAME);
  while (existing.hasNext()) {
    const folder = existing.next();
    if (!folder.isTrashed()) {
      return folder.getId();
    }
  }
  return DriveApp.createFolder(FOLDER_NAME).getId();
}

function doPost(e) {
  try {
    const body = JSON.parse((e && e.postData && e.postData.contents) || "{}");
    const expectedSecret = PropertiesService.getScriptProperties().getProperty("BRIDGE_SECRET") || "";
    if (!expectedSecret || expectedSecret.length < 12) {
      return jsonOut({ ok: false, error: "BRIDGE_SECRET is not configured in Script Properties." });
    }
    if (!body.secret || body.secret !== expectedSecret) {
      return jsonOut({ ok: false, error: "Unauthorized secret." });
    }

    const action = String(body.action || "").trim();
    const token = ScriptApp.getOAuthToken();

    if (action === "ping") {
      const folderId = getOrCreateFolderId();
      return jsonOut({ ok: true, folderId: folderId, message: "Connected to 5 TB Google Drive." });
    }

    if (action === "init") {
      const fileName = String(body.fileName || ("doubt_video_" + Date.now() + ".mp4")).slice(0, 140);
      const mimeType = String(body.mimeType || "video/mp4");
      const totalBytes = Number(body.totalBytes || 0);
      if (totalBytes <= 0 || totalBytes > 524288000) {
        return jsonOut({ ok: false, error: "Video must be between 1 byte and 500 MB." });
      }
      const folderId = getOrCreateFolderId();
      const initRes = UrlFetchApp.fetch(
        "https://www.googleapis.com/upload/drive/v3/files?uploadType=resumable&fields=id,name,mimeType,size",
        {
          method: "post",
          contentType: "application/json; charset=UTF-8",
          headers: {
            Authorization: "Bearer " + token,
            "X-Upload-Content-Type": mimeType,
            "X-Upload-Content-Length": String(totalBytes),
          },
          payload: JSON.stringify({
            name: fileName,
            parents: [folderId],
          }),
          muteHttpExceptions: true,
        }
      );
      const code = initRes.getResponseCode();
      if (code < 200 || code >= 300) {
        return jsonOut({ ok: false, error: "Upload init failed (" + code + "): " + initRes.getContentText() });
      }
      const headers = initRes.getAllHeaders();
      const uploadUrl = headers.Location || headers.location || "";
      if (!uploadUrl) {
        return jsonOut({ ok: false, error: "Google Drive did not return a resumable upload URL." });
      }
      return jsonOut({ ok: true, uploadUrl: uploadUrl });
    }

    if (action === "finish") {
      const fileId = String(body.fileId || "").trim();
      if (!fileId) return jsonOut({ ok: false, error: "Missing fileId." });
      DriveApp.getFileById(fileId).setSharing(DriveApp.Access.ANYONE_WITH_LINK, DriveApp.Permission.VIEW);
      return jsonOut({
        ok: true,
        fileId: fileId,
        viewUrl: "https://drive.google.com/file/d/" + fileId + "/view",
      });
    }

    if (action === "delete") {
      const fileId = String(body.fileId || "").trim();
      if (!fileId) return jsonOut({ ok: false, error: "Missing fileId." });
      const delRes = UrlFetchApp.fetch(
        "https://www.googleapis.com/drive/v3/files/" + encodeURIComponent(fileId),
        {
          method: "delete",
          headers: { Authorization: "Bearer " + token },
          muteHttpExceptions: true,
        }
      );
      const dCode = delRes.getResponseCode();
      if (dCode !== 200 && dCode !== 204 && dCode !== 404) {
        return jsonOut({ ok: false, error: "Delete failed (" + dCode + "): " + delRes.getContentText() });
      }
      return jsonOut({ ok: true, deleted: true });
    }

    return jsonOut({ ok: false, error: "Unknown action: " + action });
  } catch (err) {
    return jsonOut({ ok: false, error: String(err && err.message ? err.message : err) });
  }
}

// Run this once in the editor: DriveApp.createFolder() guarantees Apps Script requests full read/write Drive access.
// After running -> Review permissions -> Allow, deploy with:
// Deploy -> Manage deployments -> Edit (pencil) -> Version: New version -> Deploy.
function authorizeDriveOnce() {
  return getOrCreateFolderId();
}
