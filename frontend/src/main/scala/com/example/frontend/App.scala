package com.example.frontend

import org.scalajs.dom
import org.scalajs.dom.{document, window, XMLHttpRequest}
import com.example.shared._
import io.circe.parser._
import io.circe.syntax._
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object App {
  val apiUrl = "http://localhost:8080"
  
  private val dateFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' hh:mm a")

  def main(args: Array[String]): Unit = {
    document.addEventListener("DOMContentLoaded", { (_: dom.Event) =>
      setupEventListeners()
      loadDocuments()
      loadEvents()
    })
  }

  def setupEventListeners(): Unit = {
    document.getElementById("addDocBtn").addEventListener("click", { (_: dom.Event) =>
      createDocument()
    })

    document.getElementById("addEventBtn").addEventListener("click", { (_: dom.Event) =>
      createEvent()
    })
  }

  def apiCall(method: String, url: String, data: Option[String] = None, 
              onSuccess: String => Unit, onError: String => Unit): Unit = {
    val xhr = new XMLHttpRequest()
    xhr.open(method, url)
    xhr.setRequestHeader("Content-Type", "application/json")
    
    xhr.onload = { (_: dom.Event) =>
      if (xhr.status >= 200 && xhr.status < 300) {
        onSuccess(xhr.responseText)
      } else {
        onError(s"Error: ${xhr.status}")
      }
    }
    
    xhr.onerror = { (_: dom.Event) =>
      onError("Network error - please check if the backend is running")
    }
    
    data match {
      case Some(d) => xhr.send(d)
      case None => xhr.send()
    }
  }

  def loadDocuments(): Unit = {
    showLoading("documentsList")
    apiCall("GET", s"$apiUrl/api/documents", None,
      onSuccess = { response =>
        decode[ApiResponse[List[Document]]](response) match {
          case Right(apiResp) if apiResp.success =>
            displayDocuments(apiResp.data.getOrElse(List.empty))
          case _ =>
            showError("documentsList", "Failed to load documents")
        }
      },
      onError = { error =>
        showError("documentsList", s"Error loading documents: $error")
      }
    )
  }

  def displayDocuments(docs: List[Document]): Unit = {
    val container = document.getElementById("documentsList")
    
    if (docs.isEmpty) {
      container.innerHTML = """
        <div class="empty-state">
          <p>📄 No documents yet</p>
          <p style="font-size: 0.9rem; margin-top: 8px;">Create your first document above!</p>
        </div>
      """
    } else {
      container.innerHTML = docs.map { doc =>
        val tagsHtml = doc.tags.map(tag => s"""<span class="tag">$tag</span>""").mkString(" ")
        s"""
          <div class="item">
            <h3>${escapeHtml(doc.title)}</h3>
            <p>${escapeHtml(doc.content)}</p>
            <div class="item-meta">
              <span>📅 ${doc.createdAt.format(dateFormatter)}</span>
              <div>$tagsHtml</div>
            </div>
            <button class="btn btn-danger deleteDocBtn" data-id="${doc.id}" style="margin-top: 12px;">Delete</button>
          </div>
        """
      }.mkString("")

      attachDeleteListeners("deleteDocBtn", deleteDocument)
    }
  }

  def createDocument(): Unit = {
    val title = document.getElementById("docTitle").asInstanceOf[dom.html.Input].value.trim
    val content = document.getElementById("docContent").asInstanceOf[dom.html.TextArea].value.trim
    val tagsInput = document.getElementById("docTags").asInstanceOf[dom.html.Input].value
    
    if (title.isEmpty || content.isEmpty) {
      window.alert("Please fill in both title and content")
      return
    }
    
    val tags = tagsInput.split(",").map(_.trim).filter(_.nonEmpty).toList
    val req = CreateDocumentRequest(title, content, tags)
    
    apiCall("POST", s"$apiUrl/api/documents", Some(req.asJson.noSpaces),
      onSuccess = { _ =>
        clearDocumentForm()
        loadDocuments()
        showNotification("Document created successfully!", "success")
      },
      onError = { error =>
        window.alert(s"Error creating document: $error")
      }
    )
  }

  def deleteDocument(id: String): Unit = {
    if (!window.confirm("Are you sure you want to delete this document?")) return
    
    apiCall("DELETE", s"$apiUrl/api/documents/$id", None,
      onSuccess = { _ =>
        loadDocuments()
        showNotification("Document deleted", "success")
      },
      onError = { error =>
        window.alert(s"Error deleting document: $error")
      }
    )
  }

  def loadEvents(): Unit = {
    showLoading("eventsList")
    apiCall("GET", s"$apiUrl/api/events", None,
      onSuccess = { response =>
        decode[ApiResponse[List[CalendarEvent]]](response) match {
          case Right(apiResp) if apiResp.success =>
            displayEvents(apiResp.data.getOrElse(List.empty))
          case _ =>
            showError("eventsList", "Failed to load events")
        }
      },
      onError = { error =>
        showError("eventsList", s"Error loading events: $error")
      }
    )
  }

  def displayEvents(events: List[CalendarEvent]): Unit = {
    val container = document.getElementById("eventsList")
    
    if (events.isEmpty) {
      container.innerHTML = """
        <div class="empty-state">
          <p>📅 No events scheduled</p>
          <p style="font-size: 0.9rem; margin-top: 8px;">Add your first event above!</p>
        </div>
      """
    } else {
      container.innerHTML = events.map { event =>
        val locationHtml = event.location.map(loc => s"""<span>📍 ${escapeHtml(loc)}</span>""").getOrElse("")
        s"""
          <div class="item">
            <h3>${escapeHtml(event.title)}</h3>
            <p>${escapeHtml(event.description)}</p>
            <div class="item-meta">
              <span>🕐 ${event.startTime.format(dateFormatter)}</span>
              <span>→ ${event.endTime.format(dateFormatter)}</span>
              $locationHtml
            </div>
            <button class="btn btn-danger deleteEventBtn" data-id="${event.id}" style="margin-top: 12px;">Delete</button>
          </div>
        """
      }.mkString("")

      attachDeleteListeners("deleteEventBtn", deleteEvent)
    }
  }

  def createEvent(): Unit = {
    val title = document.getElementById("eventTitle").asInstanceOf[dom.html.Input].value.trim
    val desc = document.getElementById("eventDesc").asInstanceOf[dom.html.TextArea].value.trim
    val startStr = document.getElementById("eventStart").asInstanceOf[dom.html.Input].value
    val endStr = document.getElementById("eventEnd").asInstanceOf[dom.html.Input].value
    val location = document.getElementById("eventLocation").asInstanceOf[dom.html.Input].value.trim

    if (title.isEmpty || startStr.isEmpty || endStr.isEmpty) {
      window.alert("Please fill in title, start time, and end time")
      return
    }

    val start = LocalDateTime.parse(startStr + ":00")
    val end = LocalDateTime.parse(endStr + ":00")

    if (end.isBefore(start)) {
      window.alert("End time must be after start time")
      return
    }

    val req = CreateEventRequest(
      title, 
      desc, 
      start, 
      end, 
      if (location.nonEmpty) Some(location) else None
    )
    
    apiCall("POST", s"$apiUrl/api/events", Some(req.asJson.noSpaces),
      onSuccess = { _ =>
        clearEventForm()
        loadEvents()
        showNotification("Event created successfully!", "success")
      },
      onError = { error =>
        window.alert(s"Error creating event: $error")
      }
    )
  }

  def deleteEvent(id: String): Unit = {
    if (!window.confirm("Are you sure you want to delete this event?")) return
    
    apiCall("DELETE", s"$apiUrl/api/events/$id", None,
      onSuccess = { _ =>
        loadEvents()
        showNotification("Event deleted", "success")
      },
      onError = { error =>
        window.alert(s"Error deleting event: $error")
      }
    )
  }

  // Helper functions
  private def clearDocumentForm(): Unit = {
    document.getElementById("docTitle").asInstanceOf[dom.html.Input].value = ""
    document.getElementById("docContent").asInstanceOf[dom.html.TextArea].value = ""
    document.getElementById("docTags").asInstanceOf[dom.html.Input].value = ""
  }

  private def clearEventForm(): Unit = {
    document.getElementById("eventTitle").asInstanceOf[dom.html.Input].value = ""
    document.getElementById("eventDesc").asInstanceOf[dom.html.TextArea].value = ""
    document.getElementById("eventStart").asInstanceOf[dom.html.Input].value = ""
    document.getElementById("eventEnd").asInstanceOf[dom.html.Input].value = ""
    document.getElementById("eventLocation").asInstanceOf[dom.html.Input].value = ""
  }

  private def attachDeleteListeners(className: String, deleteFunc: String => Unit): Unit = {
    val buttons = document.getElementsByClassName(className)
    for (i <- 0 until buttons.length) {
      val btn = buttons(i).asInstanceOf[dom.html.Button]
      btn.addEventListener("click", { (_: dom.Event) =>
        deleteFunc(btn.getAttribute("data-id"))
      })
    }
  }

  private def showLoading(containerId: String): Unit = {
    val container = document.getElementById(containerId)
    container.innerHTML = """
      <div class="loading">
        <div class="spinner"></div>
        <p>Loading...</p>
      </div>
    """
  }

  private def showError(containerId: String, message: String): Unit = {
    val container = document.getElementById(containerId)
    container.innerHTML = s"""
      <div class="empty-state">
        <p style="color: var(--danger);">⚠️ $message</p>
      </div>
    """
  }

  private def showNotification(message: String, notifType: String): Unit = {
    // Simple console notification - can be enhanced with toast notifications
    println(s"[$notifType] $message")
  }

  private def escapeHtml(text: String): String = {
    text
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;")
      .replace("'", "&#039;")
  }
}