// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.digital

import grails.gorm.transactions.Transactional

/** Architecture and change-board registers. Lists you fill in. */
@Transactional
class DigitalGoldService {

    private String npub(String npubOwner) {
        String n = npubOwner?.trim()
        if (!n) throw new IllegalArgumentException('company required')
        n
    }

    private static String required(Object value, String label) {
        String n = value?.toString()?.trim()
        if (!n) throw new IllegalArgumentException("${label} is required")
        n
    }

    private static String oneOf(Object value, List<String> allowed, String fallback, String label) {
        String n = (value ?: fallback).toString().trim().toUpperCase()
        if (!(n in allowed)) throw new IllegalArgumentException("${label} must be ${allowed.join(' or ')}")
        n
    }

    private static void owned(Object row, String owner, String label) {
        if (!row || row.npubOwner != owner) throw new IllegalArgumentException("${label} not found")
    }

    List<Map> principles(String npubOwner) {
        ArchitecturePrinciple.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, statement: it.statement]
        }
    }

    Map addPrinciple(String npubOwner, Map fields) {
        ArchitecturePrinciple row = new ArchitecturePrinciple(
            npubOwner: npub(npubOwner),
            name: required(fields.name, 'name'),
            statement: fields.statement as String,
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, statement: row.statement]
    }

    List<Map> decisions(String npubOwner) {
        ArchitectureDecision.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, principleId: it.principleId, choice: it.choice, roadmapNote: it.roadmapNote, decisionStatus: it.decisionStatus]
        }
    }

    Map addDecision(String npubOwner, Map fields) {
        String owner = npub(npubOwner)
        Long principleId = fields.principleId ? (fields.principleId as Long) : null
        if (principleId) owned(ArchitecturePrinciple.get(principleId), owner, 'principle')
        ArchitectureDecision row = new ArchitectureDecision(
            npubOwner: owner,
            name: required(fields.name, 'name'),
            principleId: principleId,
            choice: fields.choice as String,
            roadmapNote: fields.roadmapNote as String,
            decisionStatus: oneOf(fields.decisionStatus, ['PROPOSED', 'ACCEPTED'], 'PROPOSED', 'status'),
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, principleId: row.principleId, choice: row.choice, roadmapNote: row.roadmapNote, decisionStatus: row.decisionStatus]
    }

    List<Map> boards(String npubOwner) {
        ChangeBoard.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, meetNote: it.meetNote]
        }
    }

    Map addBoard(String npubOwner, Map fields) {
        ChangeBoard row = new ChangeBoard(
            npubOwner: npub(npubOwner),
            name: required(fields.name, 'name'),
            meetNote: fields.meetNote as String,
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, meetNote: row.meetNote]
    }

    List<Map> boardDecisions(String npubOwner) {
        ChangeBoardDecision.findAllByNpubOwner(npub(npubOwner), [sort: 'id', order: 'desc']).collect {
            [id: it.id, boardId: it.boardId, changeId: it.changeId, outcome: it.outcome, note: it.note]
        }
    }

    Map addBoardDecision(String npubOwner, Map fields) {
        String owner = npub(npubOwner)
        if (fields.boardId == null || !fields.boardId.toString().trim()) throw new IllegalArgumentException('board is required')
        Long boardId = fields.boardId as Long
        owned(ChangeBoard.get(boardId), owner, 'board')
        Long changeId = fields.changeId ? (fields.changeId as Long) : null
        if (changeId) owned(ITChange.get(changeId), owner, 'IT change')
        ChangeBoardDecision row = new ChangeBoardDecision(
            npubOwner: owner,
            boardId: boardId,
            changeId: changeId,
            outcome: oneOf(fields.outcome, ['APPROVE', 'DEFER', 'REJECT'], 'DEFER', 'outcome'),
            note: fields.note as String,
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, boardId: row.boardId, changeId: row.changeId, outcome: row.outcome, note: row.note]
    }
}
