package com.modules.training

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable data class TrainingCourseResponse(val id:String,val code:String,val name:String,val description:String?,val validityDays:Int?,val warningDaysBeforeExpiration:Int,val active:Boolean)
@Serializable data class CreateTrainingCourseRequest(val code:String,val name:String,val description:String?=null,val validityDays:Int?=null,val warningDaysBeforeExpiration:Int=30)
@Serializable data class EmployeeTrainingResponse(val id:String,val employeeId:String,val courseId:String,val courseCode:String,val courseName:String,val assignedDate:String,val dueDate:String?,val startedDate:String?,val completedDate:String?,val expirationDate:String?,val status:String,val effectiveStatus:String,val score:String?,val provider:String?,val notes:String?,val originalFileName:String?=null,val documentContentType:String?=null,val hasDocument:Boolean=false)
@Serializable data class AssignTrainingRequest(val employeeId:String,val courseId:String,val assignedDate:String?=null,val dueDate:String?=null,val provider:String?=null,val notes:String?=null)
@Serializable data class UpdateEmployeeTrainingRequest(val status:String,val startedDate:String?=null,val completedDate:String?=null,val expirationDate:String?=null,val score:String?=null,val provider:String?=null,val notes:String?=null)
@Serializable data class TrainingRequirementResponse(val id:String,val courseId:String,val courseCode:String,val courseName:String,val locationId:String?,val siteId:String?,val requirementLevel:String)
@Serializable data class CreateTrainingRequirementRequest(val courseId:String,val locationId:String?=null,val siteId:String?=null,val requirementLevel:String="REQUIRED")
@Serializable data class TrainingIssueResponse(val employeeId:String,val employeeName:String,val courseId:String,val courseName:String,val issue:String,val dueDate:String?=null,val expirationDate:String?=null)
@Serializable data class TrainingDashboardResponse(val assignedCount:Int,val overdueCount:Int,val expiring30DaysCount:Int,val expiredCount:Int,val issues:List<TrainingIssueResponse>)
@Serializable data class MissingTrainingReason(val courseId:String,val courseName:String,val reason:String)

data class TrainingDocumentRecord(val assignmentId:UUID,val storageKey:String?,val originalFileName:String?,val contentType:String?)
data class TrainingDocumentDownload(val fileName:String,val contentType:String,val bytes:ByteArray)
