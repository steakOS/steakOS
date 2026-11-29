// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.human

import grails.gorm.transactions.Transactional

/** Training, benefits, and workforce measures on the People desk. */
@Transactional
class HrGoldService {

    private String npub(String npubOwner) {
        String n = npubOwner?.trim()
        if (!n) throw new IllegalArgumentException('company required')
        n
    }

    private static String required(Object name) {
        String n = name?.toString()?.trim()
        if (!n) throw new IllegalArgumentException('name is required')
        n
    }

    List<Map> courses(String npubOwner) {
        TrainingCourse.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, description: it.description]
        }
    }

    Map addCourse(String npubOwner, Map fields) {
        TrainingCourse row = new TrainingCourse(npubOwner: npub(npubOwner), name: required(fields.name), description: fields.description as String, status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, description: row.description]
    }

    List<Map> records(String npubOwner) {
        TrainingRecord.findAllByNpubOwner(npub(npubOwner), [sort: 'id', order: 'desc']).collect {
            [id: it.id, courseId: it.courseId, personName: it.personName, completed: it.completed]
        }
    }

    Map addRecord(String npubOwner, Map fields) {
        String owner = npub(npubOwner)
        Long courseId = fields.courseId as Long
        TrainingCourse course = TrainingCourse.get(courseId)
        if (!course || course.npubOwner != owner) throw new IllegalArgumentException('course not found')
        String done = (fields.completed ?: 'NO').toString().toUpperCase()
        if (!(done in ['YES', 'NO'])) throw new IllegalArgumentException('completed must be YES or NO')
        TrainingRecord row = new TrainingRecord(npubOwner: owner, courseId: courseId, personName: required(fields.personName), completed: done, status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, courseId: row.courseId, personName: row.personName, completed: row.completed]
    }

    List<Map> benefits(String npubOwner) {
        EmployeeBenefit.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, payForm: it.payForm, note: it.note]
        }
    }

    Map addBenefit(String npubOwner, Map fields) {
        String form = (fields.payForm ?: 'FIAT').toString().toUpperCase()
        if (!(form in ['FIAT', 'BITCOIN'])) throw new IllegalArgumentException('pay form must be FIAT or BITCOIN')
        EmployeeBenefit row = new EmployeeBenefit(npubOwner: npub(npubOwner), name: required(fields.name), payForm: form, note: fields.note as String, status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, payForm: row.payForm, note: row.note]
    }

    List<Map> measures(String npubOwner) {
        WorkforceMeasure.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, period: it.period, measureValue: it.measureValue]
        }
    }

    Map addMeasure(String npubOwner, Map fields) {
        WorkforceMeasure row = new WorkforceMeasure(npubOwner: npub(npubOwner), name: required(fields.name), period: fields.period as String, measureValue: fields.measureValue as String, status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, period: row.period, measureValue: row.measureValue]
    }
}
