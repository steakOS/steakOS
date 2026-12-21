// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//     http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package steakos.configuration

import grails.gorm.transactions.Transactional
import groovy.util.logging.Slf4j
import steakos.asset.PhysicalAsset
import steakos.capability.KnowledgeCapability
import steakos.capability.Project
import steakos.catalogue.CatalogueItem
import steakos.core.Task
import steakos.delivery.DeliveryRun
import steakos.development.DevelopmentProject
import steakos.development.IpRecord
import steakos.development.StageGate
import steakos.digital.ItTicket
import steakos.digital.Solution
import steakos.finance.Budget
import steakos.generic.ContentCompanionService
import steakos.generic.ObjectContent
import steakos.grrc.ComplianceItem
import steakos.grrc.RiskItem
import steakos.human.TrainingCourse
import steakos.production.BillOfMaterials
import steakos.sales.Customer
import steakos.sales.Market
import steakos.sales.Opportunity
import steakos.sales.SalesChannel
import steakos.sales.SalesPlan
import steakos.service.Inquiry
import steakos.stakeholder.StakeholderParty
import steakos.strategy.Competitor
import steakos.strategy.StrategyItem
import steakos.supplychain.WarehouseSite

/**
 * Gold-desk play data for the three demo companies.
 * Idempotent: one marker task per company. Notes land on the content rail.
 */
@Slf4j
class DemoGoldPlayService {

    static final String MARKER = 'Gold play: poke every desk'

    ContentCompanionService contentCompanionService

    @Transactional
    Map ensure(String npubOwner, String theme) {
        String npub = npubOwner?.trim()
        if (!npub || !theme) return [skipped: true]
        if (Task.findByNpubOwnerAndName(npub, MARKER)) {
            return [npubOwner: npub, theme: theme, skipped: true, message: 'Gold play already present']
        }
        int made = 0
        switch (theme) {
            case 'steakhouse': made = steakhouse(npub); break
            case 'architects': made = architects(npub); break
            case 'toys': made = toys(npub); break
            default: return [skipped: true, message: "unknown theme ${theme}"]
        }
        Task marker = new Task(
                npubOwner: npub,
                name: MARKER,
                description: 'A tour ticket. Open a desk, open a record, and read the note on its rail.',
                status: 'OPEN',
                urgency: 1,
                importance: 2,
        )
        marker.save(failOnError: true, flush: true)
        rail(npub, marker, 'Start here',
                'This company is a play set. Each desk has a named record with a note on the rail. Nothing here is a real customer.',
                'Tour map', 'https://example.com/steakos-demo-tour')
        log.info('Gold play {} for {} ({} records)', theme, npub, made)
        [npubOwner: npub, theme: theme, skipped: false, records: made]
    }

    private int steakhouse(String npub) {
        int n = 0
        n += one(npub, Customer, 'Aunt Pepper, who rates every crust',
                'She sits by the window, knocks once for medium-rare, and twice if the pepper is shy. Also a vendor of hot sauce on Sundays.',
                [customerKind: 'PERSON', vendorRole: true, email: 'aunt.pepper@orangesteak.example', active: true],
                'Window seat rules', 'Knock once. Do not bring her a well-done steak. She will narrate the mistake to the room.')
        n += one(npub, Market, 'People who book because the window fogged up',
                'They saw the glass steam and assumed something good was happening. They were right.',
                [:], 'How they find us', 'The fog is not a marketing plan. It is a side effect of butter.')
        n += one(npub, SalesPlan, 'The Tuesday Ribeye Treaty',
                'A standing deal: two ribeyes, one quiet table, no speeches longer than the rest of the meat.',
                [status: 'ACTIVE'], 'Treaty text', 'If the table talks over the sizzle, the kitchen wins the argument.')
        n += one(npub, SalesChannel, 'The sidewalk chalkboard that yells',
                'Today it says: pepper is back, and so is the good mood.',
                [mode: 'FIELD'], 'Chalk dust', 'Rewrite it before the lunch rush. The morning version is too honest.')
        n += one(npub, Opportunity, 'A wedding that wants steak instead of cake',
                'They will cut a ribeye. There will still be cake, hidden, for the shy cousins.',
                [stage: 'PROPOSAL', contactName: 'The couple', currencyCode: 'EUR'],
                'Cake diplomacy', 'Do not announce the cake. Let the cousins find it.')
        n += one(npub, StrategyItem, 'No steak leaves without a story',
                'Vision, written on a ticket spike: every plate gets one true sentence.',
                [itemKind: 'VISION', status: 'ACTIVE'],
                'Tonight\'s sentence', 'This one rested longer than the toast.')
        n += one(npub, DevelopmentProject, 'Twelve-minute butter baste',
                'A small project to baste for twelve minutes and not a second longer, unless the pan asks.',
                [projectKind: 'REVISION', projectStatus: 'ACTIVE'],
                'Timer', 'The timer is a song. When the chorus ends, stop.')
        n += one(npub, PhysicalAsset, 'Cast iron SIZZLE-7, slightly superstitious',
                'It has never been soaked. People who try are gently escorted to the salad station.',
                [assetTag: 'SIZZLE-7', location: 'Grill line', status: 'IN_SERVICE'],
                'Care note', 'Hot water, salt, a towel, and an apology if you used soap.')
        n += one(npub, StakeholderParty, 'The neighbor who times dinner by the smoke',
                'She does not eat here. She opens her window and knows the special.',
                [partyKind: 'COMMUNITY', contactName: 'Mara from upstairs', status: 'ACTIVE'],
                'Smoke calendar', 'Tuesday is pepper. Friday is the loud table. Sunday is quiet garlic.')
        n += one(npub, Inquiry, 'The steak that arrived still introducing itself',
                'A guest said it was too rare. The kitchen said it was shy. Dessert settled it.',
                [kind: 'COMPLAINT', priority: 'NORMAL', caseStatus: 'RESOLVED', channel: 'CHAT', customerName: 'Aunt Pepper'],
                'How it ended', 'A warm cake and a second, braver steak. Both left happy.')
        n += one(npub, TrainingCourse, 'How to rest a steak longer than a speech',
                'New grill hands practice waiting. The steak teaches patience better than the poster.',
                [:], 'Lesson', 'If you can still hear the speech, the steak is not ready.')
        n += one(npub, RiskItem, 'Running out of pepper on a Friday',
                'The room notices in under a minute. Mitigation: a jar labeled DO NOT DISPLAY, which is displayed.',
                [severity: 'HIGH', likelihood: 'MEDIUM', status: 'MITIGATING', ownerName: 'Grill captain'],
                'The jar', 'It is behind the lemons. Tell only the people who can reach it without a speech.')
        n += one(npub, WarehouseSite, 'The cold room that hums in tune',
                'Staff say it hums in G. The ribs do not comment.',
                [:], 'Hum', 'If the hum stops, check the door before you check the guitar theory.')
        n += one(npub, DeliveryRun, 'Ember the heated bag, on a bicycle',
                'Ember keeps the fries opinionated until the third staircase.',
                [:], 'Route', 'Avoid the hill. The bag can do heat. The rider prefers dignity.')
        n += one(npub, ItTicket, 'The reservation book that invents wait times',
                'It once promised a table in four minutes. The table was still eating.',
                [ticketKind: 'INCIDENT', ticketStatus: 'OPEN'], 'Workaround', 'Look at the room. The room is more honest than the book.')
        n += one(npub, Project, 'Open kitchen without frightening the salads',
                'Guests can see the grill. The salads asked for a screen. Compromise: a short plant.',
                [projectStatus: 'ACTIVE'], 'The plant', 'It is a fern. It has no opinions about pepper.')
        n += one(npub, Competitor, 'The place down the street with colder plates',
                'They are fine. Their pepper is a rumor.',
                [:], 'Scout note', 'Go on a Tuesday. Order the thing they are proud of. Take no photos of our pan.')
        bom(npub, 'Ribeye for two, exploded with love')
        n
    }

    private int architects(String npub) {
        int n = 0
        n += one(npub, Customer, 'The family office that wants a kitchen with a skyline',
                'They asked for calm and then circled the gold tap in three colors of pencil.',
                [customerKind: 'ORGANIZATION', email: 'studio@heardcook.example', active: true],
                'Pencil colors', 'Gold, quieter gold, and the gold they will deny wanting.')
        n += one(npub, Market, 'Clients who say calm and mean a gold tap',
                'A segment. They bring magazine clippings and leave with a stool height they can live with.',
                [:], 'First meeting', 'Sit them down before the tap discussion. Height beats shine.')
        n += one(npub, SalesPlan, 'Billionaire Kitchen Studio, human-sized',
                'The studio draws kitchens people cook in. The billionaire part is a joke that stuck.',
                [status: 'ACTIVE'], 'The joke', 'Say it once. Then talk about the light at 4 p.m.')
        n += one(npub, DevelopmentProject, 'The secret spice drawer',
                'A drawer that looks like a panel until you know the knock. Chili lives there.',
                [projectKind: 'NPD', projectStatus: 'ACTIVE'],
                'The knock', 'Two short, one long. Do not print this on the drawing set.')
        n += one(npub, StageGate, 'The client finally sat on the stool',
                'Gate passed when someone cooked an egg without asking where the pan lived.',
                [gateStatus: 'PASSED'], 'Evidence', 'The egg was slightly late. The stool was the right height.')
        n += one(npub, IpRecord, 'Drawing of a drawer that hides the chili',
                'We will not patent a knock. We will keep the sketch in a tube labeled DOOR.',
                [recordKind: 'COPYRIGHT'], 'Tube', 'The tube says DOOR so nobody opens it looking for doors.')
        n += one(npub, StakeholderParty, 'The coastal surveyor who names every tide',
                'She corrects our floor heights with the patience of a tide chart.',
                [partyKind: 'PARTNER', contactName: 'Ivy from the beach office', status: 'ACTIVE'],
                'Tide names', 'She has a name for the one that ruins a photo. Use it in the notes.')
        n += one(npub, Inquiry, 'The tap that was gold in the photo and brass in the crate',
                'A crate arrived honest. The photo had been ambitious. We sent the right tap.',
                [kind: 'PROBLEM', priority: 'HIGH', caseStatus: 'IN_PROGRESS', channel: 'EMAIL', customerName: 'Family office'],
                'Crate note', 'Open crates in daylight. Ambition fades. Brass does not.')
        n += one(npub, StrategyItem, 'Design kitchens people cook in',
                'Mission: if a kitchen only works in a photograph, it is not finished.',
                [itemKind: 'MISSION', status: 'ACTIVE'],
                'Test', 'Can you find a spoon without a speech? Then we are done.')
        n += one(npub, PhysicalAsset, 'The sample board that has been to three beaches',
                'Sand in the hinge. The stone samples survived. The hinge complains.',
                [assetTag: 'BOARD-3', location: 'Studio wagon', status: 'IN_SERVICE'],
                'Sand', 'Do not vacuum the stone. Do vacuum the hinge. The hinge has opinions.')
        n += one(npub, KnowledgeCapability, 'Stopping a pretty kitchen from becoming a museum',
                'We know how to leave a mark that says someone fried an egg here on purpose.',
                [:], 'Marks', 'A wooden spoon scar is a feature. A velvet rope is not.')
        n += one(npub, ItTicket, 'The render farm that prefers sunsets',
                'Every test image comes back at golden hour, even when the brief says Tuesday noon.',
                [ticketKind: 'REQUEST', ticketStatus: 'OPEN'], 'Noon', 'We have asked. The farm likes sunsets. Send the noon brief again.')
        n += one(npub, RiskItem, 'A permit that arrives after the tide',
                'The drawing is ready. The tide is not on our calendar, which is the problem.',
                [severity: 'MEDIUM', likelihood: 'HIGH', status: 'OPEN', ownerName: 'Ivy'],
                'Calendar', 'Add the tide. The surveyor already did, in pencil, in the margin.')
        n += one(npub, TrainingCourse, 'Floor plans without a laser pointer',
                'New staff practice explaining a kitchen with their hands and a salt shaker.',
                [:], 'Salt shaker', 'The shaker is the island. Do not eat the model.')
        n += one(npub, Competitor, 'The studio that only draws kitchens for cameras',
                'Their taps are very gold. Their spoons are theoretical.',
                [:], 'Visit', 'Look at the drawer pulls. If they squeak, someone cooks there.')
        n += one(npub, Solution, 'A model stand that fits in a taxi',
                'The old stand needed a van. This one sulks but fits.',
                [:], 'Taxi', 'Tell the driver the model is not a cake.')
        n
    }

    private int toys(String npub) {
        int n = 0
        n += one(npub, Customer, 'The school that pays in stickers and one real invoice',
                'The invoice is serious. The stickers are also filed, because the children expect it.',
                [customerKind: 'ORGANIZATION', email: 'play@21toys.example', active: true, stakeholderRole: true],
                'Sticker file', 'Gold star means they liked the rattle. Blue star means drop it again.')
        n += one(npub, Market, 'Grownups who want a toy that clinks like a coin',
                'They smile when it clinks. The child smiles when it survives the sofa.',
                [:], 'Clink test', 'If it clinks like a coin and not like a spoon, it ships.')
        n += one(npub, SalesChannel, 'The popup that smells like crayons',
                'A weekend table. The sign is hand-lettered and slightly crooked on purpose.',
                [mode: 'FIELD'], 'Crooked sign', 'Straight signs look like a bank. We are not a bank.')
        n += one(npub, Opportunity, 'A boutique that wants a whole spring of rattles',
                'Forty rattles, one window, and a story card in every box.',
                [stage: 'NEGOTIATION', contactName: 'Window dresser', currencyCode: 'USD'],
                'Story card', 'One sentence. No moral. The rattle has the moral.')
        n += one(npub, DevelopmentProject, 'The satoshi rattle, fewer choking hazards',
                'Revision three hides the noisy bit so thoroughly that adults need the card.',
                [projectKind: 'REVISION', projectStatus: 'ACTIVE'],
                'Card', 'Shake near your ear, not near the dog.')
        n += one(npub, WarehouseSite, 'The bin where lost plush eyes reunite',
                'Eyes are bagged by color. A volunteer once tried to match them to faces. We stopped that.',
                [:], 'Eyes', 'Blue with blue. Do not improvise. The faces are already sewn.')
        n += one(npub, StakeholderParty, 'The parent council that drop-tests everything',
                'They drop toys on purpose and write kind, ruthless notes.',
                [partyKind: 'COMMUNITY', contactName: 'Drop-test committee', status: 'ACTIVE'],
                'Latest drop', 'The rattle bounced. The note said: again, from the sofa.')
        n += one(npub, Inquiry, 'The rattle that only rattles when it feels like it',
                'A parent shook it politely. The rattle wanted a committed shake.',
                [kind: 'PROBLEM', priority: 'LOW', caseStatus: 'OPEN', channel: 'WEB', customerName: 'School'],
                'Committed shake', 'We sent a card: shake like you mean the story.')
        n += one(npub, StrategyItem, 'Toys that survive a car ride and a story',
                'Strategy: if it cannot nap in a cup holder, it is not finished.',
                [itemKind: 'STRATEGY', status: 'ACTIVE'],
                'Cup holder', 'The cup holder is the toughest review we have.')
        n += one(npub, PhysicalAsset, 'The giggle-test ramp, slightly dented',
                'Toys roll down. If a grownup giggles, we keep the shape.',
                [assetTag: 'RAMP-1', location: 'Play lab', status: 'IN_SERVICE'],
                'Dent', 'The dent is from a successful toy. Do not hammer it out.')
        n += one(npub, ItTicket, 'The shop page that shows the toy upside down',
                'It was a joke. Three people bought it anyway. The joke is now a feature with a caption.',
                [ticketKind: 'CHANGE', ticketStatus: 'OPEN'], 'Caption', 'This end does not go in the soup.')
        n += one(npub, RiskItem, 'A paint that tastes interesting',
                'Interesting is not a flavor we ship. The lab paint is labeled NO LICK in two languages.',
                [severity: 'CRITICAL', likelihood: 'LOW', status: 'MITIGATING', ownerName: 'Play lab'],
                'No lick', 'The sign is large. The children read it aloud, which helps.')
        n += one(npub, TrainingCourse, 'Drop, tell a story, drop again',
                'New makers learn the rhythm. The second drop is the honest one.',
                [:], 'Rhythm', 'Drop. Story. Drop. If it still smiles, sew the eyes.')
        n += one(npub, ComplianceItem, 'Eyes sewn so tightly a suitcase cannot free them',
                'A small rule with a large stitch. Inspectors like the stitch.',
                [itemKind: 'CONTROL', status: 'ACTIVE'], 'Stitch', 'Count to four. Then one more, for the suitcase.')
        n += one(npub, Budget, 'Spring of rattles, crayon-scented',
                'Enough wood, enough thread, and a line for stickers we cannot expense but will buy.',
                [period: '2026-04', amountEur: 2400.00G, currencyCode: 'USD'],
                'Stickers', 'They are not in the budget. They are in the drawer. Both are true.')
        n += one(npub, Solution, 'A box that opens without a manual',
                'The lid is a flap that looks like a smile. Adults still look for a manual.',
                [:], 'Manual', 'There is no manual. The smile is the manual.')
        bom(npub, 'Satoshi rattle, layer by giggle')
        n
    }

    private int bom(String npub, String name) {
        CatalogueItem item = CatalogueItem.findByNpubOwner(npub)
        if (!item) return 0
        one(npub, BillOfMaterials, name,
                "A playful bill for ${item.name}. It is a demo. Please do not manufacture it in the parking lot.",
                [catalogueItem: item, bomStatus: 'DRAFT', bomStage: 'PBOM', structureLevel: 1],
                'How to read this', 'Top is the thing you can hold. Under it, the bits that make the noise or the crust.')
    }

    private int one(String npub, Class type, String name, String description, Map extra, String noteTitle, String noteBody) {
        try {
            def existing = type.createCriteria().get {
                eq('npubOwner', npub)
                eq('name', name)
                maxResults(1)
            }
            def row = existing
            if (!row) {
                row = type.newInstance()
                row.npubOwner = npub
                row.name = name
                if (row.hasProperty('description')) row.description = description
                extra?.each { k, v ->
                    if (row.hasProperty(k)) row[k] = v
                }
                row.save(failOnError: true, flush: true)
            }
            rail(npub, row, noteTitle, noteBody, null, null)
            return existing ? 0 : 1
        } catch (Exception e) {
            log.warn('Gold play skipped {} {}: {}', type.simpleName, name, e.message)
            return 0
        }
    }

    private void rail(String npub, Object row, String title, String body, String linkTitle, String url) {
        if (!contentCompanionService || !row?.id) return
        String pkg = row.class.package.name.tokenize('.').last()
        String res = row.class.simpleName
        String noteTitle = title?.take(240)
        boolean noted = ObjectContent.findByNpubOwnerAndHostResourceAndHostIdAndTitle(npub, res, row.id as Long, noteTitle)
        if (!noted) {
            contentCompanionService.addBody(npub, pkg, res, row.id as Long, [
                    title: noteTitle, bodyText: body, contentTypeCode: 'Note',
            ])
        }
        if (url && linkTitle) {
            boolean linked = ObjectContent.findByNpubOwnerAndHostResourceAndHostIdAndTitle(npub, res, row.id as Long, linkTitle)
            if (!linked) {
                contentCompanionService.addLink(npub, pkg, res, row.id as Long, [title: linkTitle, url: url])
            }
        }
    }
}
