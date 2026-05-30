/**
 * "طلبات الأسرة" - Google Apps Script Backend
 * -------------------------------------------
 * يوضع هذا الكود في Google Apps Script المرتبط بجدول بيانات Google (Google Sheets).
 * وظيفة هذا الكود هو تحويل جدول البيانات إلى قاعدة بيانات سحابية (REST API) للتطبيق.
 * 
 * طريقة التثبيت والاستخدام:
 * 1. افتح جدول بيانات Google جديد (Google Sheet).
 * 2. من القائمة العلوية اختر "الامتدادات" (Extensions) ثم "برمجة تطبيقات Apps Script" (Apps Script).
 * 3. احذف أي كود موجود فيه والصق هذا الكود بالكامل.
 * 4. اضغط على زر "حفظ" (Save).
 * 5. اضغط على "نشر" (Deploy) ثم "نشر جديد" (New deployment).
 * 6. اختر نوع الامتداد: "تطبيق ويب" (Web app).
 * 7. اضبط الإعدادات كالتالي:
 *    - Execute as: Me (بريدك الإلكتروني)
 *    - Who has access: Anyone (أي شخص)
 * 8. اضغط "Deploy" وامنح الصلاحيات المطلوبة لحسابك.
 * 9. انسخ رابط تطبيق الويب (Web App URL) والصقه في شاشة الإعدادات داخل التطبيق لبدء المزامنة السحابية فوراً!
 */

function doGet(e) {
  try {
    setupSheets(); // التأكد من وجود جميع الجداول تلقائياً عند أول تشغيل
    
    var action = e.parameter.action;
    
    if (action === "sync") {
      return jsonResponse({
        status: "success",
        users: readSheetData("Users"),
        requests: readSheetData("Requests"),
        comments: readSheetData("Comments"),
        notifications: readSheetData("Notifications"),
        announcements: readSheetData("Announcements")
      });
    }
    
    return jsonResponse({
      status: "error",
      message: "مرحباً بك في خادم طلبات الأسرة. يرجى تمرير المعامل 'action=sync' للحصول على البيانات."
    });
  } catch (error) {
    return jsonResponse({ status: "error", message: error.toString() });
  }
}

function doPost(e) {
  try {
    setupSheets();
    
    var postData;
    if (e.postData && e.postData.contents) {
      postData = JSON.parse(e.postData.contents);
    } else {
      return jsonResponse({ status: "error", message: "طلب فارغ أو غير صالح" });
    }
    
    var action = postData.action;
    var db = SpreadsheetApp.getActiveSpreadsheet();
    
    if (action === "createUser") {
      var user = postData.user;
      appendRow("Users", [user.id, user.name, user.role, user.createdAt || Date.now()]);
      return jsonResponse({ status: "success", message: "تم تسجيل المستخدم بنجاح" });
    }
    
    if (action === "createRequest") {
      var req = postData.request;
      appendRow("Requests", [
        req.id, req.userId, req.userName, req.userRole, req.title, req.description,
        req.type, req.amount || "", req.priority, req.status, req.imageUrl || "", req.createdAt || Date.now()
      ]);
      
      // إرسال إشعار تلقائي لجميع أولياء الأمور أو أصحاب المصلحة
      createNotificationDirect(
        req.userId, 
        "طلب جديد من " + req.userName, 
        req.title + " (" + req.description.substring(0, 30) + "...)"
      );
      
      return jsonResponse({ status: "success", message: "تم إنشاء الطلب وسجل بنجاح" });
    }
    
    if (action === "updateRequestStatus") {
      var reqId = postData.requestId;
      var newStatus = postData.status;
      var actorName = postData.actorName || "أحد الوالدين";
      
      var sheet = db.getSheetByName("Requests");
      var data = sheet.getDataRange().getValues();
      var found = false;
      var requestTitle = "";
      var requesterId = "";
      
      for (var i = 1; i < data.length; i++) {
        if (data[i][0] == reqId) {
          sheet.getCell(i + 1, 10).setValue(newStatus); // العمود العاشر هو الحالة Status
          requestTitle = data[i][4]; // title
          requesterId = data[i][1]; // user_id
          found = true;
          break;
        }
      }
      
      if (found) {
        var statusAr = getStatusArabic(newStatus);
        createNotificationDirect(
          requesterId,
          "تحديث على طلبك: " + requestTitle,
          "قام " + actorName + " بتغيير حالة الطلب إلى: " + statusAr
        );
        return jsonResponse({ status: "success", message: "تم تحديث الحالة بنجاح" });
      } else {
        return jsonResponse({ status: "error", message: "الطلب غير موجود" });
      }
    }
    
    if (action === "createComment") {
      var comment = postData.comment;
      appendRow("Comments", [
        comment.id, comment.requestId, comment.userId, comment.userName, comment.userRole,
        comment.comment, comment.createdAt || Date.now()
      ]);
      
      // إرسال إشعار لصاحب التعليق الآخر أو الأبناء
      var sheet = db.getSheetByName("Requests");
      var data = sheet.getDataRange().getValues();
      var requesterId = "";
      var reqTitle = "";
      for (var i = 1; i < data.length; i++) {
        if (data[i][0] == comment.requestId) {
          requesterId = data[i][1];
          reqTitle = data[i][4];
          break;
        }
      }
      
      createNotificationDirect(
        requesterId,
        "تعليق جديد على طلب: " + reqTitle,
        comment.userName + ": " + comment.comment
      );
      
      return jsonResponse({ status: "success", message: "تمت إضافة التعليق بنجاح" });
    }
    
    if (action === "createAnnouncement") {
      var announcement = postData.announcement;
      appendRow("Announcements", [
        announcement.id, announcement.title, announcement.content, 
        announcement.authorName, announcement.isPinned ? "TRUE" : "FALSE", 
        announcement.createdAt || Date.now()
      ]);
      
      // إرسال إشعار عاجل للجميع
      createNotificationDirect(
        "ALL",
        "إعلان عائلي هام جديد!",
        announcement.title
      );
      
      return jsonResponse({ status: "success", message: "تم نشر الإعلان بنجاح" });
    }
    
    if (action === "clearAll") {
      clearAllTables();
      return jsonResponse({ status: "success", message: "تمت عملية إعادة ضبط البيانات بالكامل بنجاح" });
    }
    
    return jsonResponse({ status: "error", message: "الحركة (action) المطلوبة غير معرّفة" });
  } catch (error) {
    return jsonResponse({ status: "error", message: error.toString() });
  }
}

// أدوات وتسهيلات
function jsonResponse(obj) {
  return ContentService.createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}

function setupSheets() {
  var db = SpreadsheetApp.getActiveSpreadsheet();
  
  var sheets = {
    "Users": ["id", "name", "role", "created_at"],
    "Requests": ["id", "user_id", "user_name", "user_role", "title", "description", "type", "amount", "priority", "status", "image_url", "created_at"],
    "Comments": ["id", "request_id", "user_id", "user_name", "user_role", "comment", "created_at"],
    "Notifications": ["id", "user_id", "title", "body", "read", "created_at"],
    "Announcements": ["id", "title", "content", "author_name", "is_pinned", "created_at"]
  };
  
  for (var name in sheets) {
    var sheet = db.getSheetByName(name);
    if (!sheet) {
      sheet = db.insertSheet(name);
      sheet.appendRow(sheets[name]);
      
      // تنسيق بسيط للرأس
      sheet.getRange(1, 1, 1, sheets[name].length)
        .setBackground("#4A6572")
        .setFontColor("#FFFFFF")
        .setFontWeight("bold")
        .setHorizontalAlignment("center");
    }
  }
}

function readSheetData(sheetName) {
  var db = SpreadsheetApp.getActiveSpreadsheet();
  var sheet = db.getSheetByName(sheetName);
  if (!sheet) return [];
  
  var values = sheet.getDataRange().getValues();
  if (values.length <= 1) return [];
  
  var headers = values[0];
  var list = [];
  
  for (var i = 1; i < values.length; i++) {
    var row = values[i];
    var item = {};
    for (var j = 0; j < headers.length; j++) {
      var val = row[j];
      // معالجة القيم المنطقية والأرقام
      if (val === "TRUE" || val === "true" || val === true) val = true;
      else if (val === "FALSE" || val === "false" || val === false) val = false;
      item[headers[j]] = val;
    }
    list.push(item);
  }
  return list;
}

function appendRow(sheetName, values) {
  var db = SpreadsheetApp.getActiveSpreadsheet();
  var sheet = db.getSheetByName(sheetName);
  if (sheet) {
    sheet.appendRow(values);
  }
}

function createNotificationDirect(userId, title, body) {
  var id = "n_" + Date.now() + "_" + Math.floor(Math.random() * 1000);
  appendRow("Notifications", [id, userId, title, body, "FALSE", Date.now()]);
}

function clearAllTables() {
  var db = SpreadsheetApp.getActiveSpreadsheet();
  var sheets = ["Users", "Requests", "Comments", "Notifications", "Announcements"];
  for (var i = 0; i < sheets.length; i++) {
    var sheet = db.getSheetByName(sheets[i]);
    if (sheet) {
      db.deleteSheet(sheet);
    }
  }
  setupSheets();
}

function getStatusArabic(status) {
  switch(status) {
    case "NEW": return "جديد";
    case "UNDER_REVIEW": return "قيد المراجعة";
    case "APPROVED": return "تمت الموافقة";
    case "REJECTED": return "مرفوض";
    case "COMPLETED": return "مكتمل";
    case "CANCELLED": return "ملغي";
    default: return status;
  }
}
